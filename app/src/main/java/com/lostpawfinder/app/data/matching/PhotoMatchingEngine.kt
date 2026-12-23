package com.lostpawfinder.app.data.matching

import android.graphics.Bitmap
import android.graphics.Color
import com.lostpawfinder.app.data.local.PetReportEntity
import com.lostpawfinder.app.data.media.PetMediaStore
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sqrt

data class MatchResult(
    val overallScore: Float,
    val colourScore: Float,
    val textureScore: Float,
    val structureScore: Float,
    val metadataScore: Float,
    val explanation: String
)

/**
 * Deterministic, explainable on-device photo matching pipeline:
 * 1. HSV colour histogram intersection (coat colour).
 * 2. Luminance gradient orientation histogram (fur pattern/texture).
 * 3. 64-bit perceptual difference hash (dHash) Hamming similarity (structure).
 * 4. Metadata similarity (animal type, colour, breed, markings token overlap).
 */
class PhotoMatchingEngine {

    fun compare(
        missing: PetReportEntity,
        found: PetReportEntity,
        mediaStore: PetMediaStore
    ): MatchResult {
        val bmpA = if (missing.photoPath.isNotBlank()) mediaStore.decodeBitmap(missing.photoPath, 96) else null
        val bmpB = if (found.photoPath.isNotBlank()) mediaStore.decodeBitmap(found.photoPath, 96) else null

        val hasBothPhotos = bmpA != null && bmpB != null

        val colour = if (hasBothPhotos) {
            histogramIntersection(extractHsvHistogram(bmpA!!), extractHsvHistogram(bmpB!!))
        } else {
            metadataTokenSimilarity(missing.colour, found.colour)
        }

        val texture = if (hasBothPhotos) {
            histogramIntersection(extractGradientHistogram(bmpA!!), extractGradientHistogram(bmpB!!))
        } else {
            metadataTokenSimilarity(missing.markings, found.markings)
        }

        val structure = if (hasBothPhotos) {
            dHashSimilarity(computeDHash(bmpA!!), computeDHash(bmpB!!))
        } else {
            0.35f
        }

        bmpA?.recycle()
        bmpB?.recycle()

        val metadata = computeMetadataScore(
            animalA = missing.animalType,
            animalB = found.animalType,
            breedA = missing.breed,
            breedB = found.breed,
            colourA = missing.colour,
            colourB = found.colour,
            markingsA = missing.markings,
            markingsB = found.markings
        )

        val sameAnimal = missing.animalType.equals(found.animalType, ignoreCase = true)
        val raw = if (hasBothPhotos) {
            0.30f * colour + 0.20f * texture + 0.20f * structure + 0.30f * metadata
        } else {
            0.25f * colour + 0.15f * texture + 0.60f * metadata
        }
        val overall = if (sameAnimal) raw else (raw * 0.42f)
        val clamped = overall.coerceIn(0f, 1f)

        val explanation = buildString {
            append(if (sameAnimal) "Same animal type (${missing.animalType})" else "Different animal types (${missing.animalType} vs ${found.animalType})")
            append(" • Colour ${pct(colour)}")
            if (hasBothPhotos) {
                append(" • Pattern ${pct(texture)} • Structure ${pct(structure)}")
            } else {
                append(" • Metadata-assisted (photo missing)")
            }
            append(" • Details ${pct(metadata)}")
        }

        return MatchResult(
            overallScore = clamped,
            colourScore = colour.coerceIn(0f, 1f),
            textureScore = texture.coerceIn(0f, 1f),
            structureScore = structure.coerceIn(0f, 1f),
            metadataScore = metadata.coerceIn(0f, 1f),
            explanation = explanation
        )
    }

    private fun pct(v: Float): String = "${(v * 100).toInt()}%"

    private fun extractHsvHistogram(bitmap: Bitmap): FloatArray {
        val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
        val bins = 12 * 4 // 12 hue bins × 4 saturation/value buckets
        val hist = FloatArray(bins)
        val hsv = FloatArray(3)
        val total = (scaled.width * scaled.height).toFloat()
        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                Color.colorToHSV(scaled.getPixel(x, y), hsv)
                val hBin = ((hsv[0] / 360f) * 12f).toInt().coerceIn(0, 11)
                val svBin = when {
                    hsv[2] < 0.25f -> 0
                    hsv[1] < 0.20f -> 1
                    hsv[1] < 0.55f -> 2
                    else -> 3
                }
                hist[hBin * 4 + svBin] += 1f / total
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        return hist
    }

    private fun extractGradientHistogram(bitmap: Bitmap): FloatArray {
        val w = 32
        val h = 32
        val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
        val lum = FloatArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val p = scaled.getPixel(x, y)
                lum[y * w + x] =
                    0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)
            }
        }
        if (scaled !== bitmap) scaled.recycle()

        val hist = FloatArray(8)
        var sum = 0f
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val gx = lum[y * w + (x + 1)] - lum[y * w + (x - 1)]
                val gy = lum[(y + 1) * w + x] - lum[(y - 1) * w + x]
                val mag = sqrt(gx * gx + gy * gy)
                if (mag > 4f) {
                    val angle = Math.toDegrees(atan2(gy.toDouble(), gx.toDouble())).let {
                        if (it < 0) it + 180.0 else it
                    }
                    val bin = ((angle / 180.0) * 8.0).toInt().coerceIn(0, 7)
                    hist[bin] += mag
                    sum += mag
                }
            }
        }
        if (sum > 0f) {
            for (i in hist.indices) hist[i] /= sum
        }
        return hist
    }

    private fun computeDHash(bitmap: Bitmap): Long {
        val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val left = luma(scaled.getPixel(x, y))
                val right = luma(scaled.getPixel(x + 1, y))
                if (left > right) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        return hash
    }

    private fun luma(pixel: Int): Int =
        (Color.red(pixel) * 299 + Color.green(pixel) * 587 + Color.blue(pixel) * 114) / 1000

    companion object {
        const val MIN_MATCH_THRESHOLD = 0.45f

        fun histogramIntersection(a: FloatArray, b: FloatArray): Float {
            val n = min(a.size, b.size)
            var sum = 0f
            for (i in 0 until n) sum += min(a[i], b[i])
            return sum.coerceIn(0f, 1f)
        }

        fun dHashSimilarity(hashA: Long, hashB: Long): Float {
            val dist = java.lang.Long.bitCount(hashA xor hashB)
            return (1f - dist / 64f).coerceIn(0f, 1f)
        }

        fun computeMetadataScore(
            animalA: String,
            animalB: String,
            breedA: String,
            breedB: String,
            colourA: String,
            colourB: String,
            markingsA: String,
            markingsB: String
        ): Float {
            val animalScore = if (animalA.equals(animalB, ignoreCase = true)) 1f else 0f
            val colourScore = metadataTokenSimilarity(colourA, colourB)
            val breedScore = metadataTokenSimilarity(breedA, breedB)
            val markingsScore = metadataTokenSimilarity(markingsA, markingsB)
            return (0.40f * animalScore + 0.30f * colourScore + 0.15f * breedScore + 0.15f * markingsScore)
                .coerceIn(0f, 1f)
        }

        fun metadataTokenSimilarity(a: String, b: String): Float {
            val tokensA = tokenize(a)
            val tokensB = tokenize(b)
            if (tokensA.isEmpty() || tokensB.isEmpty()) return 0f
            val intersection = tokensA.intersect(tokensB).size.toFloat()
            val union = tokensA.union(tokensB).size.toFloat()
            return if (union == 0f) 0f else (intersection / union).coerceIn(0f, 1f)
        }

        private fun tokenize(input: String): Set<String> =
            input.lowercase(Locale.ROOT)
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 2 }
                .toSet()

        fun similarityBucket(score: Float): String = when {
            score >= 0.78f -> "Strong visual similarity"
            score >= 0.62f -> "Good possible match"
            else -> "Possible match"
        }

        fun isLikelySameColourLabel(a: String, b: String): Boolean {
            if (a.isBlank() || b.isBlank()) return false
            return abs(metadataTokenSimilarity(a, b)) >= 0.5f
        }
    }
}
