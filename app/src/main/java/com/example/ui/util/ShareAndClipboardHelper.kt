package com.example.ui.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.model.CardTemplate
import com.example.domain.model.Poem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ShareAndClipboardHelper {

    fun copyPoemWithAttribution(context: Context, poem: Poem) {
        val text = buildString {
            append(poem.urdu.trim())
            if (poem.roman.isNotBlank()) {
                append("\n\n")
                append(poem.roman.trim())
            }
            append("\n\n— MR DEVIL Poetry")
        }
        copyToClipboard(context, "MR DEVIL Poetry", text)
    }

    fun copyOnlyUrdu(context: Context, poem: Poem) {
        copyToClipboard(context, "Urdu Poetry", poem.urdu.trim())
    }

    private fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun sharePoemAsText(context: Context, poem: Poem) {
        val shareBody = buildString {
            append(poem.urdu.trim())
            if (poem.roman.isNotBlank()) {
                append("\n\n")
                append(poem.roman.trim())
            }
            append("\n\n— ${poem.author} | MR DEVIL Poetry")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        context.startActivity(Intent.createChooser(intent, "Share Poetry"))
    }

    fun sharePlainText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String = "application/json", title: String = "Export poetry.json") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    suspend fun renderPoemCardBitmap(
        context: Context,
        poem: Poem,
        template: CardTemplate,
        showRoman: Boolean = true
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                template.startColor.toInt(),
                template.endColor.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle atmospheric corner vignette
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.frameColor.toInt()
            alpha = 16
        }
        canvas.drawCircle(width * 0.85f, height * 0.16f, 340f, glowPaint)

        // 2. Thin double gold frame
        val outerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = template.frameColor.toInt()
            alpha = 180
        }
        canvas.drawRoundRect(RectF(44f, 44f, width - 44f, height - 44f), 28f, 28f, outerFrame)

        val innerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = template.frameColor.toInt()
            alpha = 85
        }
        canvas.drawRoundRect(RectF(58f, 58f, width - 58f, height - 58f), 20f, 20f, innerFrame)

        // Load bundled fonts
        val urduTypeface = loadUrduTypeface(context)
        val serifTypeface = ResourcesCompat.getFont(context, R.font.cormorant_garamond)
            ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
            ?: Typeface.SANS_SERIF

        // 3. Top category pill + subtle crimson ornament
        val categoryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansTypeface
            textSize = 26f
            letterSpacing = 0.16f
            color = template.signatureColor.toInt()
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${poem.category.uppercase()}  •  ${poem.type.uppercase()}",
            width / 2f,
            138f,
            categoryPaint
        )

        val crimsonAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC41E3A.toInt()
            strokeWidth = 3f
        }
        canvas.drawLine(width / 2f - 48f, 162f, width / 2f + 48f, 162f, crimsonAccent)

        // 4. Urdu text block
        val textWidth = width - 190
        val lineCount = poem.urdu.lines().size.coerceAtLeast(2)
        val urduSize = when {
            lineCount <= 2 -> 56f
            lineCount <= 4 -> 48f
            lineCount <= 7 -> 40f
            else -> 34f
        }
        val urduPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = urduTypeface
            textSize = urduSize
            color = template.urduColor.toInt()
        }
        val urduLayout = StaticLayout.Builder
            .obtain(poem.urdu.trim(), 0, poem.urdu.trim().length, urduPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.55f)
            .setIncludePad(true)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .build()

        // 5. Roman Urdu block
        val romanLayout = if (showRoman && poem.roman.isNotBlank()) {
            val romanPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(serifTypeface, Typeface.ITALIC)
                textSize = if (lineCount <= 4) 32f else 27f
                color = template.romanColor.toInt()
            }
            StaticLayout.Builder
                .obtain(poem.roman.trim(), 0, poem.roman.trim().length, romanPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(8f, 1.28f)
                .setIncludePad(true)
                .build()
        } else null

        val gapBetween = if (romanLayout != null) 54f else 0f
        val totalContentHeight = urduLayout.height + gapBetween + (romanLayout?.height ?: 0)
        val availableTop = 210f
        val availableBottom = height - 240f
        val startY = (availableTop + ((availableBottom - availableTop) - totalContentHeight) / 2f)
            .coerceAtLeast(availableTop)

        canvas.save()
        canvas.translate((width - textWidth) / 2f, startY)
        urduLayout.draw(canvas)
        canvas.restore()

        if (romanLayout != null) {
            canvas.save()
            canvas.translate((width - textWidth) / 2f, startY + urduLayout.height + gapBetween)
            romanLayout.draw(canvas)
            canvas.restore()
        }

        // 6. Bottom divider + MR monogram watermark + MR DEVIL signature
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.frameColor.toInt()
            alpha = 90
            strokeWidth = 1.5f
        }
        canvas.drawLine(140f, height - 188f, width - 140f, height - 188f, dividerPaint)

        // Draw MR Monogram Watermark on the left side of footer
        drawMrWatermark(
            canvas = canvas,
            left = 96f,
            top = height - 166f,
            size = 86f,
            goldColor = template.signatureColor.toInt()
        )

        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifTypeface
            textSize = 34f
            color = template.signatureColor.toInt()
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("— ${poem.author}", width - 98f, height - 122f, authorPaint)

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansTypeface
            textSize = 20f
            letterSpacing = 0.18f
            color = template.romanColor.toInt()
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("MR DEVIL POETRY", width - 98f, height - 90f, brandPaint)

        bitmap
    }

    private fun loadUrduTypeface(context: Context): Typeface {
        return try {
            Typeface.createFromAsset(context.assets, "fonts/NotoNastaliqUrdu.ttf")
        } catch (_: Exception) {
            ResourcesCompat.getFont(context, R.font.noto_nastaliq_urdu) ?: Typeface.DEFAULT
        }
    }

    private fun drawMrWatermark(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        goldColor: Int
    ) {
        val s = size / 108f
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(s, s)

        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0A0A0E.toInt()
            alpha = 215
        }
        canvas.drawRoundRect(RectF(6f, 6f, 102f, 102f), 22f, 22f, badgeFill)

        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = goldColor
            alpha = 180
        }
        canvas.drawRoundRect(RectF(6f, 6f, 102f, 102f), 22f, 22f, badgeBorder)

        val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = goldColor
        }
        val mPath = Path().apply {
            moveTo(28f, 35f); lineTo(32f, 35f); lineTo(32f, 65f); lineTo(28f, 65f); close()
            moveTo(25.5f, 35f); lineTo(33.5f, 35f); lineTo(33.5f, 36.6f); lineTo(25.5f, 36.6f); close()
            moveTo(25.5f, 63.4f); lineTo(34.5f, 63.4f); lineTo(34.5f, 65f); lineTo(25.5f, 65f); close()
            moveTo(29.5f, 35f); lineTo(33.2f, 35f); lineTo(42.5f, 61.5f); lineTo(39.5f, 61.5f); close()
            moveTo(40.5f, 61.5f); lineTo(49.5f, 35f); lineTo(51.5f, 35f); lineTo(42.5f, 61.5f); close()
            moveTo(49.5f, 35f); lineTo(53.2f, 35f); lineTo(53.2f, 65f); lineTo(49.5f, 65f); close()
            moveTo(48f, 35f); lineTo(55f, 35f); lineTo(55f, 36.6f); lineTo(48f, 36.6f); close()
            moveTo(48f, 63.4f); lineTo(54.5f, 63.4f); lineTo(54.5f, 65f); lineTo(48f, 65f); close()
        }
        canvas.drawPath(mPath, letterPaint)

        val rPath = Path().apply {
            moveTo(55f, 38f); lineTo(59f, 38f); lineTo(59f, 68f); lineTo(55f, 68f); close()
            moveTo(52.2f, 38f); lineTo(66f, 38f); lineTo(66f, 39.6f); lineTo(52.2f, 39.6f); close()
            moveTo(52.5f, 66.4f); lineTo(61.5f, 66.4f); lineTo(61.5f, 68f); lineTo(52.5f, 68f); close()
            moveTo(59f, 38f)
            lineTo(66.5f, 38f)
            cubicTo(74.5f, 38f, 78.5f, 41.2f, 78.5f, 45.8f)
            cubicTo(78.5f, 50.5f, 74.2f, 53.5f, 66.2f, 53.5f)
            lineTo(59f, 53.5f)
            lineTo(59f, 51.8f)
            lineTo(65.5f, 51.8f)
            cubicTo(71.2f, 51.8f, 74.2f, 49.4f, 74.2f, 45.8f)
            cubicTo(74.2f, 42.2f, 71.2f, 39.6f, 65.5f, 39.6f)
            lineTo(59f, 39.6f)
            close()
            moveTo(63.5f, 52.8f)
            lineTo(67.8f, 52.8f)
            lineTo(78.2f, 66.4f)
            lineTo(81.2f, 66.4f)
            lineTo(81.2f, 68f)
            lineTo(74.5f, 68f)
            close()
        }
        canvas.drawPath(rPath, letterPaint)

        val crimsonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC41E3A.toInt()
        }
        canvas.drawRect(27f, 73.2f, 73f, 74.8f, crimsonPaint)
        canvas.drawCircle(77.5f, 74f, 1.4f, crimsonPaint)
        canvas.restore()
    }

    suspend fun sharePoemImageCard(context: Context, bitmap: Bitmap) {
        val uri: Uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val file = File(dir, "mr_devil_poetry_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Poetry Card"))
    }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = "MR_DEVIL_Poetry_${System.currentTimeMillis()}.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/MR DEVIL Poetry"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("Could not create image record"))
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: return@withContext Result.failure(IllegalStateException("Could not open output stream"))

                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    Result.success("Saved to Pictures/MR DEVIL Poetry")
                } else {
                    val dir = File(
                        context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                        "MR DEVIL Poetry"
                    ).apply { mkdirs() }
                    val file = File(dir, fileName)
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    Result.success("Saved to ${file.absolutePath}")
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
