package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.*
import androidx.core.net.toUri
import com.example.data.Track
import kotlin.math.abs

data class AuraPalette(
    val dominant: Color,
    val neonAccent: Color,
    val screenBacklight: Color,
    val darkBackground: Color,
    val secondaryAccent: Color,
    val lcdGlow: Color,
    val lcdText: Color,
    val eqGradientTop: Color,
    val eqGradientBottom: Color,
    val chassisStart: Color,
    val chassisEnd: Color
)

object ColorExtractor {

    fun getPaletteForTrack(context: android.content.Context, track: Track): AuraPalette {
        val albumId = track.albumId
        if (albumId != null) {
            try {
                val artUri = android.content.ContentUris.withAppendedId(
                    "content://media/external/audio/albumart".toUri(),
                    albumId
                )
                context.contentResolver.openInputStream(artUri).use { stream ->
                    val bitmap = android.graphics.BitmapFactory.decodeStream(stream)
                    if (bitmap != null) return extractPaletteFromBitmap(bitmap)
                }
            } catch (_: Exception) {}
        }
        try {
            val cacheFile = java.io.File(context.cacheDir, "album_art_${track.id}.jpg")
            if (cacheFile.exists()) {
                val bitmap = android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath)
                if (bitmap != null) return extractPaletteFromBitmap(bitmap)
            }
        } catch (_: Exception) {}
        return extractPaletteFromGenerator(track.id)
    }

    fun extractPaletteFromBitmap(bitmap: Bitmap): AuraPalette {
        try {
            // Scale to 64x64 for speed, sample every 2px for better coverage
            val scaledBitmap = bitmap.scale(64, 64, false)
            val colorScores = mutableMapOf<Int, Float>() // quantized color → vibrancy score

            for (y in 0 until 64 step 2) {
                for (x in 0 until 64 step 2) {
                    val pixel = scaledBitmap[x, y]
                    if (AndroidColor.alpha(pixel) < 200) continue

                    // Quantize by /24 — better discrimination than /32, less noise than /16
                    val r = (AndroidColor.red(pixel) / 24) * 24
                    val g = (AndroidColor.green(pixel) / 24) * 24
                    val b = (AndroidColor.blue(pixel) / 24) * 24
                    val quantized = AndroidColor.rgb(r, g, b)

                    val hsv = FloatArray(3)
                    AndroidColor.colorToHSV(quantized, hsv)
                    val sat = hsv[1]
                    val bri = hsv[2]

                    // Skip near-black and near-white — they look bad as neon accents
                    if (bri < 0.12f) continue
                    if (sat < 0.08f && bri > 0.85f) continue

                    // Score = frequency-weighted vibrancy
                    // Vibrant colors get higher scores even if less frequent
                    val vibrancyBoost = (sat * bri) * 2.5f + 0.5f
                    val current = colorScores[quantized] ?: 0f
                    colorScores[quantized] = current + vibrancyBoost
                }
            }

            if (colorScores.isEmpty()) return extractPaletteFromGenerator(1)

            // Sort by score descending
            val sortedByScore = colorScores.entries.sortedByDescending { it.value }.map { it.key }

            // neonAccent = highest vibrancy-scored color
            val accentInt = sortedByScore.first()
            val hsvAccent = FloatArray(3)
            AndroidColor.colorToHSV(accentInt, hsvAccent)

            // Force neonAccent to maximum saturation and brightness for that hue
            val neonAccentHsv = floatArrayOf(hsvAccent[0], 1.0f, 1.0f)
            val neonAccent = Color(AndroidColor.HSVToColor(neonAccentHsv))

            // secondaryAccent = highest-scored color with hue at least 30° away from accent
            val secondaryInt = sortedByScore.drop(1).firstOrNull { candidate ->
                val hsvCandidate = FloatArray(3)
                AndroidColor.colorToHSV(candidate, hsvCandidate)
                val hueDiff = abs(hsvCandidate[0] - hsvAccent[0])
                val wrappedDiff = minOf(hueDiff, 360f - hueDiff)
                wrappedDiff >= 30f
            } ?: run {
                // Fallback: triadic complement (+120°)
                val complementHue = (hsvAccent[0] + 120f) % 360f
                AndroidColor.HSVToColor(floatArrayOf(complementHue, 1.0f, 1.0f))
            }
            val hsvSec = FloatArray(3)
            AndroidColor.colorToHSV(secondaryInt, hsvSec)
            val secondaryAccent = Color(AndroidColor.HSVToColor(floatArrayOf(hsvSec[0], 1.0f, 0.95f)))

            // dominant = raw most-frequent pixel (used for chassis base hue)
            val dominantInt = colorScores.entries.maxByOrNull {
                // Re-rank by frequency only (no vibrancy boost) for dominant
                val hsv = FloatArray(3); AndroidColor.colorToHSV(it.key, hsv); it.value / ((hsv[1] * hsv[2]) * 2.5f + 0.5f)
            }?.key ?: accentInt

            val hsvDom = FloatArray(3)
            AndroidColor.colorToHSV(dominantInt, hsvDom)

            // Chassis Neutrality: Limit saturation so it looks like painted metal, not neon plastic.
            val chassisSat = hsvDom[1].coerceAtMost(0.15f)

            // dominant -> Chassis Secondary (lighter metal/plastic)
            val dominant = Color(AndroidColor.HSVToColor(floatArrayOf(hsvDom[0], chassisSat, 0.12f)))

            // darkBackground -> Chassis Primary (dark metal/graphite)
            val darkBackground = Color(AndroidColor.HSVToColor(floatArrayOf(hsvDom[0], chassisSat, 0.05f)))

            // Try to find a 3rd distinct color for the LCD screen backlight
            val tertiaryInt = sortedByScore.drop(1).firstOrNull { candidate ->
                val hsvCandidate = FloatArray(3)
                AndroidColor.colorToHSV(candidate, hsvCandidate)
                val diff1 = minOf(abs(hsvCandidate[0] - hsvAccent[0]), 360f - abs(hsvCandidate[0] - hsvAccent[0]))
                val diff2 = minOf(abs(hsvCandidate[0] - hsvSec[0]), 360f - abs(hsvCandidate[0] - hsvSec[0]))
                diff1 >= 30f && diff2 >= 30f
            }

            val hsvTert = FloatArray(3)
            if (tertiaryInt != null) {
                AndroidColor.colorToHSV(tertiaryInt, hsvTert)
            } else {
                // Fallback: an analogous hue to the accent for the backlight
                hsvTert[0] = (hsvAccent[0] + 45f) % 360f
            }

            // screenBacklight: glowing LCD glass
            val screenBacklight = Color(AndroidColor.HSVToColor(floatArrayOf(hsvTert[0], 0.65f, 0.25f)))

            val lcdGlow = Color(AndroidColor.HSVToColor(floatArrayOf(hsvTert[0], 0.8f, 1.0f)))
            val lcdText = Color(AndroidColor.HSVToColor(floatArrayOf(hsvTert[0], 0.15f, 1.0f)))
            
            return AuraPalette(
                dominant = dominant,
                neonAccent = neonAccent,
                screenBacklight = screenBacklight,
                darkBackground = darkBackground,
                secondaryAccent = secondaryAccent,
                lcdGlow = lcdGlow,
                lcdText = lcdText,
                eqGradientTop = neonAccent,
                eqGradientBottom = secondaryAccent,
                chassisStart = dominant,
                chassisEnd = darkBackground
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return extractPaletteFromGenerator(1)
        }
    }

    fun extractPaletteFromGenerator(trackId: Int): AuraPalette {
        // 12 distinct archetypes so any library size gets varied palettes
        // Uses trackId % 12 for even distribution
        val archetypeHues = floatArrayOf(
            160f,  // 0: Neon Green (mint)
            195f,  // 1: Cyber Cyan
            220f,  // 2: Electric Blue
            270f,  // 3: Deep Violet
            300f,  // 4: Hot Magenta
            330f,  // 5: Neon Pink
            0f,    // 6: Atomic Red
            20f,   // 7: Ember Orange
            40f,   // 8: Amber Gold
            60f,   // 9: Neon Yellow
            90f,   // 10: Acid Lime
            130f   // 11: Spring Green
        )
        val archetypeSecondaryOffsets = floatArrayOf(
            120f, 150f, 180f, 120f, 150f, 180f,
            120f, 150f, 180f, 120f, 150f, 180f
        )

        val index = ((trackId % 12) + 12) % 12 // safe mod for negative IDs
        val h = archetypeHues[index]
        val secH = (h + archetypeSecondaryOffsets[index]) % 360f

        // Use a small hue spread derived from trackId so same-archetype tracks still differ slightly
        val hueVariation = ((trackId / 12) % 5) * 4f // 0°, 4°, 8°, 12°, 16° variation
        val finalH = (h + hueVariation) % 360f

        val bitmap = createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }
        drawProceduralArt(canvas, paint, trackId, 64, finalH, secH)

        val screenBacklightHsv = floatArrayOf((finalH + 45f) % 360f, 0.65f, 0.25f)
        val lcdGlow = Color(AndroidColor.HSVToColor(floatArrayOf(screenBacklightHsv[0], 0.8f, 1.0f)))
        val lcdText = Color(AndroidColor.HSVToColor(floatArrayOf(screenBacklightHsv[0], 0.15f, 1.0f)))
        
        val dom = Color(AndroidColor.HSVToColor(floatArrayOf(finalH, 0.15f, 0.12f)))
        val darkBg = Color(AndroidColor.HSVToColor(floatArrayOf(finalH, 0.15f, 0.05f)))
        val neonAcc = Color(AndroidColor.HSVToColor(floatArrayOf(finalH, 1.0f, 1.0f)))
        val secAcc = Color(AndroidColor.HSVToColor(floatArrayOf(secH, 1.0f, 1.0f)))

        return AuraPalette(
            dominant = dom,
            neonAccent = neonAcc,
            screenBacklight = Color(AndroidColor.HSVToColor(screenBacklightHsv)),
            darkBackground = darkBg,
            secondaryAccent = secAcc,
            lcdGlow = lcdGlow,
            lcdText = lcdText,
            eqGradientTop = neonAcc,
            eqGradientBottom = secAcc,
            chassisStart = dom,
            chassisEnd = darkBg
        )
    }

    private fun drawProceduralArt(
        canvas: Canvas, paint: Paint, trackId: Int,
        size: Int, primaryHue: Float, secondaryHue: Float
    ) {
        val center = size / 2f
        val primaryColor = AndroidColor.HSVToColor(floatArrayOf(primaryHue, 1.0f, 0.9f))
        val secondaryColor = AndroidColor.HSVToColor(floatArrayOf(secondaryHue, 1.0f, 0.8f))

        canvas.drawColor(AndroidColor.HSVToColor(floatArrayOf(primaryHue, 0.9f, 0.06f)))

        when (trackId % 6) {
            0 -> {
                paint.color = primaryColor; paint.style = Paint.Style.FILL
                canvas.drawCircle(center, center, center * 0.7f, paint)
                paint.color = secondaryColor
                canvas.drawCircle(center, center, center * 0.4f, paint)
                paint.color = primaryColor; paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f
                canvas.drawCircle(center, center, center * 0.88f, paint)
            }
            1 -> {
                paint.color = primaryColor; paint.style = Paint.Style.FILL
                canvas.drawRect(size * 0.15f, size * 0.15f, size * 0.85f, size * 0.85f, paint)
                paint.color = secondaryColor; paint.style = Paint.Style.STROKE; paint.strokeWidth = 5f
                canvas.drawLine(0f, 0f, size.toFloat(), size.toFloat(), paint)
                canvas.drawLine(0f, size.toFloat(), size.toFloat(), 0f, paint)
            }
            2 -> {
                paint.color = primaryColor; paint.style = Paint.Style.STROKE; paint.strokeWidth = 6f
                val path = Path().apply {
                    moveTo(0f, size * 0.5f)
                    lineTo(size * 0.3f, size * 0.3f)
                    lineTo(size * 0.6f, size * 0.7f)
                    lineTo(size.toFloat(), size * 0.5f)
                }
                canvas.drawPath(path, paint)
                paint.style = Paint.Style.FILL; paint.color = secondaryColor
                canvas.drawCircle(center, center, 10f, paint)
            }
            3 -> {
                paint.color = primaryColor; paint.style = Paint.Style.FILL
                canvas.drawCircle(center, center, center * 0.75f, paint)
                paint.color = secondaryColor
                canvas.drawRect(size * 0.28f, size * 0.28f, size * 0.72f, size * 0.72f, paint)
            }
            4 -> {
                paint.color = primaryColor; paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f
                canvas.drawCircle(center, center, center * 0.5f, paint)
                canvas.drawCircle(center, center, center * 0.8f, paint)
                paint.color = secondaryColor; paint.style = Paint.Style.FILL
                canvas.drawRect(0f, size * 0.42f, size.toFloat(), size * 0.58f, paint)
            }
            else -> {
                paint.color = primaryColor; paint.style = Paint.Style.FILL
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                paint.color = secondaryColor
                canvas.drawCircle(center, center, center * 0.52f, paint)
                paint.color = AndroidColor.HSVToColor(floatArrayOf(primaryHue, 0.6f, 1.0f))
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f
                canvas.drawCircle(center, center, center * 0.75f, paint)
            }
        }
    }
}
