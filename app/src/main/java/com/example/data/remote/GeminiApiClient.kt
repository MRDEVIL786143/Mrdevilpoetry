package com.example.data.remote

import com.example.data.local.SecureKeyStorage
import com.example.domain.model.GeminiErrorType
import com.example.domain.model.GeminiResult
import com.example.domain.model.GeneratedSher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

@Serializable
private data class GeminiGeneratedEnvelope(
    val shers: List<GeminiSherItem> = emptyList()
)

@Serializable
private data class GeminiSherItem(
    val urdu: String = "",
    val roman: String = ""
)

@Serializable
private data class GeminiApiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val error: GeminiApiError? = null
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiContent? = null
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart> = emptyList()
)

@Serializable
private data class GeminiPart(
    val text: String? = null
)

@Serializable
private data class GeminiApiError(
    val code: Int = 0,
    val message: String = "",
    val status: String = ""
)

class GeminiApiClient(
    private val secureKeyStorage: SecureKeyStorage,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun generateShayari(
        category: String,
        mood: String
    ): GeminiResult = generateShayariBatch(category = category, count = 5, mood = mood)

    suspend fun generateShayariBatch(
        category: String,
        count: Int = 10,
        mood: String = "Soulful & Classical"
    ): GeminiResult = withContext(Dispatchers.IO) {
        val safeCount = count.coerceIn(1, 10)
        val apiKey = secureKeyStorage.getApiKey()
        if (apiKey.isNullOrBlank()) {
            return@withContext GeminiResult.Error(
                type = GeminiErrorType.MISSING_KEY,
                message = "No Gemini API key saved. Add your API key in Settings to generate poetry."
            )
        }

        val prompt = """
            You are an acclaimed Urdu literary poet writing in the refined, soulful tradition of classical and modern Urdu shayari.
            Write exactly $safeCount completely ORIGINAL 2-line Urdu shers (couplets) for the category "$category" with the mood "$mood".
            Requirements:
            1. Every couplet must be 100% original and newly composed — NEVER copy famous poets or existing verses.
            2. Each sher must have two rhythmic, poetic lines separated by a newline character (\n).
            3. Provide both authentic Urdu script ("urdu") and accurate Roman Urdu transliteration ("roman").
            4. Do NOT include any emojis, numbering, author names, markdown fences, or explanations.
            5. Return strictly valid JSON matching this schema:
               {"shers":[{"urdu":"line 1\nline 2","roman":"line 1\nline 2"}]}
        """.trimIndent()

        val requestPayload = """
            {
              "contents": [{
                "parts": [{"text": ${org.json.JSONObject.quote(prompt)}}]
              }],
              "generationConfig": {
                "temperature": 0.92,
                "responseMimeType": "application/json",
                "responseSchema": {
                  "type": "OBJECT",
                  "properties": {
                    "shers": {
                      "type": "ARRAY",
                      "items": {
                        "type": "OBJECT",
                        "properties": {
                          "urdu": { "type": "STRING" },
                          "roman": { "type": "STRING" }
                        },
                        "required": ["urdu", "roman"]
                      }
                    }
                  },
                  "required": ["shers"]
                }
              }
            }
        """.trimIndent()

        executeGeminiCall(
            apiKey = apiKey,
            payloadJson = requestPayload,
            category = category
        )
    }

    suspend fun testApiKey(candidateKey: String): GeminiResult = withContext(Dispatchers.IO) {
        val trimmed = candidateKey.trim()
        if (trimmed.isBlank()) {
            return@withContext GeminiResult.Error(
                type = GeminiErrorType.MISSING_KEY,
                message = "Please enter an API key first."
            )
        }

        val payload = """
            {
              "contents": [{
                "parts": [{"text": "Reply with valid JSON: {\"shers\":[{\"urdu\":\"سلام\",\"roman\":\"Salaam\"}]}"}]
              }],
              "generationConfig": {
                "temperature": 0.1,
                "maxOutputTokens": 64,
                "responseMimeType": "application/json"
              }
            }
        """.trimIndent()

        executeGeminiCall(
            apiKey = trimmed,
            payloadJson = payload,
            category = "Test"
        )
    }

    private fun executeGeminiCall(
        apiKey: String,
        payloadJson: String,
        category: String
    ): GeminiResult {
        return try {
            val body = payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(ENDPOINT_URL)
                .header("x-goog-api-key", apiKey)
                .header("Content-Type", "application/json")
                .post(body)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val code = response.code

                if (code == 400 || code == 401 || code == 403) {
                    val serverMsg = parseErrorMessage(rawBody)
                    return GeminiResult.Error(
                        type = GeminiErrorType.INVALID_KEY,
                        message = "Invalid or unauthorized API key (HTTP $code). ${serverMsg.ifBlank { "Check your Gemini API key in Settings." }}"
                    )
                }

                if (code == 429) {
                    return GeminiResult.Error(
                        type = GeminiErrorType.RATE_LIMIT,
                        message = "Rate limit or quota reached (HTTP 429). Please wait a moment and retry."
                    )
                }

                if (!response.isSuccessful) {
                    val serverMsg = parseErrorMessage(rawBody)
                    return GeminiResult.Error(
                        type = GeminiErrorType.UNKNOWN,
                        message = "Gemini request failed (HTTP $code). ${serverMsg.ifBlank { "Please try again." }}"
                    )
                }

                val apiResponse = json.decodeFromString<GeminiApiResponse>(rawBody)
                val textContent = apiResponse.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull { !it.text.isNullOrBlank() }
                    ?.text
                    ?.trim()

                if (textContent.isNullOrBlank()) {
                    return GeminiResult.Error(
                        type = GeminiErrorType.PARSE_ERROR,
                        message = "Gemini returned an empty response. Tap Retry to try again."
                    )
                }

                val cleanedJson = stripMarkdownFences(textContent)
                val envelope = json.decodeFromString<GeminiGeneratedEnvelope>(cleanedJson)
                val validShers = envelope.shers
                    .filter { it.urdu.isNotBlank() && it.roman.isNotBlank() }
                    .map { item ->
                        GeneratedSher(
                            urdu = item.urdu.trim(),
                            roman = item.roman.trim(),
                            category = category,
                            type = "2-line sher"
                        )
                    }

                if (validShers.isEmpty()) {
                    return GeminiResult.Error(
                        type = GeminiErrorType.PARSE_ERROR,
                        message = "No valid poetry couplets found in the JSON response. Please retry."
                    )
                }

                GeminiResult.Success(validShers)
            }
        } catch (e: UnknownHostException) {
            GeminiResult.Error(
                type = GeminiErrorType.NO_INTERNET,
                message = "No internet connection. Please connect to the internet and retry."
            )
        } catch (e: SocketTimeoutException) {
            GeminiResult.Error(
                type = GeminiErrorType.NO_INTERNET,
                message = "Connection timed out while contacting Gemini. Please retry."
            )
        } catch (e: IOException) {
            GeminiResult.Error(
                type = GeminiErrorType.NO_INTERNET,
                message = "Network error (${e.message ?: "offline"}). Check your connection and retry."
            )
        } catch (e: kotlinx.serialization.SerializationException) {
            GeminiResult.Error(
                type = GeminiErrorType.PARSE_ERROR,
                message = "Could not parse strict JSON from Gemini response. Tap Retry."
            )
        } catch (e: Exception) {
            GeminiResult.Error(
                type = GeminiErrorType.UNKNOWN,
                message = "Unexpected error: ${e.message ?: "Please retry."}"
            )
        }
    }

    private fun parseErrorMessage(rawBody: String): String {
        return try {
            val parsed = json.decodeFromString<GeminiApiResponse>(rawBody)
            parsed.error?.message.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun stripMarkdownFences(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```json")) {
            text = text.removePrefix("```json").trim()
        } else if (text.startsWith("```")) {
            text = text.removePrefix("```").trim()
        }
        if (text.endsWith("```")) {
            text = text.removeSuffix("```").trim()
        }
        return text
    }

    companion object {
        private const val ENDPOINT_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"
    }
}
