package com.lostpawfinder.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class PetMediaStore(private val context: Context) {

    private val photoDir: File
        get() = File(context.filesDir, "pet_photos").apply { mkdirs() }

    suspend fun copyFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val outFile = File(photoDir, "pet_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bounds = BitmapFactory.decodeStream(input) ?: return@withContext null
                val scaled = scaleDown(bounds, maxSide = 1024)
                FileOutputStream(outFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                if (scaled !== bounds) bounds.recycle()
                scaled.recycle()
            } ?: return@withContext null
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun createSamplePetPhoto(
        fileName: String,
        animalType: String,
        coatHex: String,
        accentHex: String,
        bgTopHex: String,
        bgBottomHex: String,
        spotted: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val outFile = File(photoDir, fileName)
        if (outFile.exists() && outFile.length() > 0L) return@withContext outFile.absolutePath

        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, size.toFloat(),
                Color.parseColor(bgTopHex),
                Color.parseColor(bgBottomHex),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Subtle horizon/grass arc
        val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(45, 59, 42, 32)
        }
        canvas.drawOval(RectF(-60f, 385f, size + 60f, 640f), groundPaint)

        val coat = Color.parseColor(coatHex)
        val accent = Color.parseColor(accentHex)
        val coatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = coat }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2B1F18") }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        when (animalType.lowercase()) {
            "cat" -> {
                // Body
                canvas.drawOval(RectF(156f, 270f, 356f, 470f), coatPaint)
                // Ears (pointed triangles)
                val leftEar = Path().apply {
                    moveTo(165f, 185f); lineTo(155f, 92f); lineTo(232f, 152f); close()
                }
                val rightEar = Path().apply {
                    moveTo(347f, 185f); lineTo(357f, 92f); lineTo(280f, 152f); close()
                }
                canvas.drawPath(leftEar, coatPaint)
                canvas.drawPath(rightEar, coatPaint)
                val leftInner = Path().apply {
                    moveTo(178f, 165f); lineTo(171f, 114f); lineTo(216f, 152f); close()
                }
                val rightInner = Path().apply {
                    moveTo(334f, 165f); lineTo(341f, 114f); lineTo(296f, 152f); close()
                }
                canvas.drawPath(leftInner, accentPaint)
                canvas.drawPath(rightInner, accentPaint)
                // Head
                canvas.drawCircle(256f, 215f, 96f, coatPaint)
                if (spotted) {
                    canvas.drawCircle(205f, 190f, 34f, accentPaint)
                    canvas.drawOval(RectF(255f, 320f, 330f, 395f), accentPaint)
                }
                // Eyes
                canvas.drawOval(RectF(206f, 194f, 232f, 224f), darkPaint)
                canvas.drawOval(RectF(280f, 194f, 306f, 224f), darkPaint)
                canvas.drawCircle(214f, 203f, 5f, whitePaint)
                canvas.drawCircle(288f, 203f, 5f, whitePaint)
                // Nose
                val nose = Path().apply {
                    moveTo(244f, 236f); lineTo(268f, 236f); lineTo(256f, 250f); close()
                }
                canvas.drawPath(nose, accentPaint)
                // Whiskers
                val whisker = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(170, 43, 31, 24)
                    strokeWidth = 4f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(145f, 232f, 212f, 240f, whisker)
                canvas.drawLine(145f, 254f, 212f, 252f, whisker)
                canvas.drawLine(367f, 232f, 300f, 240f, whisker)
                canvas.drawLine(367f, 254f, 300f, 252f, whisker)
            }
            "bird" -> {
                // Body
                canvas.drawOval(RectF(164f, 190f, 348f, 430f), coatPaint)
                // Wing
                canvas.drawOval(RectF(180f, 240f, 275f, 385f), accentPaint)
                // Head
                canvas.drawCircle(256f, 175f, 76f, coatPaint)
                // Crest
                val crest = Path().apply {
                    moveTo(235f, 108f); lineTo(258f, 62f); lineTo(278f, 110f); close()
                }
                canvas.drawPath(crest, accentPaint)
                // Beak
                val beak = Path().apply {
                    moveTo(244f, 185f); lineTo(298f, 198f); lineTo(244f, 214f); close()
                }
                canvas.drawPath(beak, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E8712B")
                })
                // Eye
                canvas.drawCircle(232f, 165f, 14f, darkPaint)
                canvas.drawCircle(228f, 161f, 4f, whitePaint)
            }
            else -> {
                // Dog body & chest
                canvas.drawOval(RectF(146f, 280f, 366f, 478f), coatPaint)
                canvas.drawOval(RectF(206f, 300f, 306f, 430f), accentPaint)
                // Floppy ears
                canvas.drawOval(RectF(110f, 150f, 200f, 295f), accentPaint)
                canvas.drawOval(RectF(312f, 150f, 402f, 295f), accentPaint)
                // Head
                canvas.drawCircle(256f, 218f, 100f, coatPaint)
                if (spotted) {
                    canvas.drawCircle(298f, 192f, 38f, accentPaint)
                    canvas.drawCircle(196f, 340f, 28f, accentPaint)
                }
                // Snout
                canvas.drawOval(RectF(202f, 224f, 310f, 294f), accentPaint)
                // Eyes
                canvas.drawCircle(214f, 195f, 14f, darkPaint)
                canvas.drawCircle(298f, 195f, 14f, darkPaint)
                canvas.drawCircle(209f, 190f, 4.5f, whitePaint)
                canvas.drawCircle(293f, 190f, 4.5f, whitePaint)
                // Nose & smile
                canvas.drawOval(RectF(236f, 232f, 276f, 260f), darkPaint)
                val smile = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#2B1F18")
                    style = Paint.Style.STROKE
                    strokeWidth = 5f
                    strokeCap = Paint.Cap.ROUND
                }
                val arc = RectF(228f, 252f, 284f, 282f)
                canvas.drawArc(arc, 15f, 150f, false, smile)
            }
        }

        FileOutputStream(outFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        bmp.recycle()
        outFile.absolutePath
    }

    fun decodeBitmap(path: String, targetSize: Int = 128): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            var sample = 1
            while (opts.outWidth / sample > targetSize * 2 && opts.outHeight / sample > targetSize * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, decodeOpts)
        }.getOrNull()
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (width * ratio).toInt().coerceAtLeast(1),
            (height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
