package com.example.data.remote

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class PoetrySyncService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    /**
     * Downloads the remote poetry.json to a local cache file with HTTP Range resume support,
     * then stream-parses it in chunks of [chunkSize] using [JsonReader] to handle 10,000+ poems
     * with minimal memory overhead.
     */
    suspend fun streamDownloadAndParse(
        context: Context,
        url: String,
        resumeFromEntryIndex: Int,
        chunkSize: Int = 500,
        onProgress: suspend (processed: Int, estimatedTotal: Int, statusText: String) -> Unit,
        onChunk: suspend (chunk: List<PoemDto>, endIndex: Int) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Invalid poetry feed URL"))
        }

        val syncDir = File(context.cacheDir, "poetry_sync").apply { mkdirs() }
        val completedFile = File(syncDir, "sync_poetry_complete.json")
        val partFile = File(syncDir, "sync_poetry.json.part")
        val metaFile = File(syncDir, "sync_url.txt")

        try {
            val previousUrl = if (metaFile.exists()) metaFile.readText() else ""
            if (previousUrl != cleanUrl) {
                completedFile.delete()
                partFile.delete()
                metaFile.writeText(cleanUrl)
            }

            // Step 1: Download if not already completed from a mid-import interruption
            if (!completedFile.exists() || resumeFromEntryIndex == 0) {
                if (resumeFromEntryIndex == 0 && completedFile.exists()) {
                    completedFile.delete()
                }

                var existingBytes = if (partFile.exists()) partFile.length() else 0L
                val requestBuilder = Request.Builder()
                    .url(cleanUrl)
                    .header("Accept", "application/json")
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    when (response.code) {
                        416 -> {
                            // Range not satisfiable -> file is already complete
                            if (partFile.exists() && partFile.length() > 0) {
                                partFile.renameTo(completedFile)
                            } else {
                                return@withContext Result.failure(IOException("Server returned HTTP 416"))
                            }
                        }
                        206 -> {
                            val remainingLen = response.body?.contentLength() ?: -1L
                            val totalBytes = if (remainingLen > 0) existingBytes + remainingLen else -1L
                            val estEntries = if (totalBytes > 0) (totalBytes / 320L).toInt().coerceAtLeast(1) else 0
                            response.body?.byteStream()?.use { input ->
                                FileOutputStream(partFile, true).use { output ->
                                    val buffer = ByteArray(16 * 1024)
                                    var downloaded = existingBytes
                                    var bytesRead: Int
                                    var lastReport = 0L
                                    while (input.read(buffer).also { bytesRead = it } != -1) {
                                        output.write(buffer, 0, bytesRead)
                                        downloaded += bytesRead
                                        if (downloaded - lastReport >= 64 * 1024) {
                                            lastReport = downloaded
                                            val estDone = (downloaded / 320L).toInt()
                                            onProgress(
                                                estDone,
                                                estEntries,
                                                if (estEntries > 0) {
                                                    "Downloading library... ${formatNum(estDone)} / ${formatNum(estEntries)}"
                                                } else {
                                                    "Downloading library... ${downloaded / 1024} KB"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            partFile.renameTo(completedFile)
                        }
                        in 200..299 -> {
                            val totalBytes = response.body?.contentLength() ?: -1L
                            val estEntries = if (totalBytes > 0) (totalBytes / 320L).toInt().coerceAtLeast(1) else 0
                            if (partFile.exists()) partFile.delete()
                            response.body?.byteStream()?.use { input ->
                                FileOutputStream(partFile, false).use { output ->
                                    val buffer = ByteArray(16 * 1024)
                                    var downloaded = 0L
                                    var bytesRead: Int
                                    var lastReport = 0L
                                    while (input.read(buffer).also { bytesRead = it } != -1) {
                                        output.write(buffer, 0, bytesRead)
                                        downloaded += bytesRead
                                        if (downloaded - lastReport >= 64 * 1024) {
                                            lastReport = downloaded
                                            val estDone = (downloaded / 320L).toInt()
                                            onProgress(
                                                estDone,
                                                estEntries,
                                                if (estEntries > 0) {
                                                    "Downloading library... ${formatNum(estDone)} / ${formatNum(estEntries)}"
                                                } else {
                                                    "Downloading library... ${downloaded / 1024} KB"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            partFile.renameTo(completedFile)
                        }
                        else -> {
                            return@withContext Result.failure(IOException("Server returned HTTP ${response.code}"))
                        }
                    }
                }
            }

            if (!completedFile.exists() || completedFile.length() == 0L) {
                return@withContext Result.failure(IOException("Empty response from server"))
            }

            val estTotalEntries = (completedFile.length() / 320L).toInt().coerceAtLeast(1)
            var currentIndex = 0
            val batch = ArrayList<PoemDto>(chunkSize)

            JsonReader(InputStreamReader(BufferedInputStream(FileInputStream(completedFile)), Charsets.UTF_8)).use { reader ->
                reader.isLenient = true
                if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        val dto = readPoemObject(reader)
                        if (dto != null && dto.id.isNotBlank() && dto.urdu.isNotBlank()) {
                            currentIndex++
                            if (currentIndex <= resumeFromEntryIndex) {
                                continue
                            }
                            batch.add(dto)
                            if (batch.size >= chunkSize) {
                                onChunk(batch.toList(), currentIndex)
                                batch.clear()
                                val displayTotal = maxOf(estTotalEntries, currentIndex)
                                onProgress(
                                    currentIndex,
                                    displayTotal,
                                    "Importing library... ${formatNum(currentIndex)} / ${formatNum(displayTotal)}"
                                )
                            }
                        }
                    }
                    reader.endArray()
                }
            }

            if (batch.isNotEmpty()) {
                onChunk(batch.toList(), currentIndex)
                batch.clear()
            }
            onProgress(currentIndex, currentIndex, "Finalizing ${formatNum(currentIndex)} poems...")

            // Clean up completed file after successful parse
            completedFile.delete()
            Result.success(currentIndex)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun readPoemObject(reader: JsonReader): PoemDto? {
        if (reader.peek() != JsonToken.BEGIN_OBJECT) {
            reader.skipValue()
            return null
        }
        var id = ""
        var category = "Zindagi"
        var type = "2-line sher"
        var urdu = ""
        var roman = ""
        var author = "MR DEVIL"
        var dateAdded = "2026-12-01"
        var isFavorite = false
        var source = "classic"

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = readStringOrSkip(reader)
                "category" -> category = readStringOrSkip(reader).ifBlank { "Zindagi" }
                "type" -> type = readStringOrSkip(reader).ifBlank { "2-line sher" }
                "urdu" -> urdu = readStringOrSkip(reader)
                "roman" -> roman = readStringOrSkip(reader)
                "author" -> author = readStringOrSkip(reader).ifBlank { "MR DEVIL" }
                "dateAdded" -> dateAdded = readStringOrSkip(reader).ifBlank { "2026-12-01" }
                "isFavorite" -> isFavorite = if (reader.peek() == JsonToken.BOOLEAN) reader.nextBoolean() else {
                    reader.skipValue(); false
                }
                "source" -> source = readStringOrSkip(reader).ifBlank { "classic" }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return PoemDto(
            id = id,
            category = category,
            type = type,
            urdu = urdu,
            roman = roman,
            author = author,
            dateAdded = dateAdded,
            isFavorite = isFavorite,
            source = source
        )
    }

    private fun readStringOrSkip(reader: JsonReader): String {
        return when (reader.peek()) {
            JsonToken.STRING -> reader.nextString()
            JsonToken.NUMBER -> reader.nextString()
            JsonToken.NULL -> {
                reader.nextNull()
                ""
            }
            else -> {
                reader.skipValue()
                ""
            }
        }
    }

    private fun formatNum(n: Int): String = java.text.NumberFormat.getIntegerInstance().format(n)
}
