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

data class AuraPalette(
    val dominant: Color,
    val neonAccent: Color,
    val screenBacklight: Color,
    val darkBackground: Color,
    val secondaryAccent: Color,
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
                    if (bitmap != null) {
                        return extractPaletteFromBitmap(bitmap)
                    }
                }
            } catch (_: Exception) {
                // ignore
            }
        }
        
        try {
            val cacheFile = java.io.File(context.cacheDir, "album_art_${track.id}.jpg")
            if (cacheFile.exists()) {
                val bitmap = android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath)
                if (bitmap != null) {
                    return extractPaletteFromBitmap(bitmap)
                }
            }
        } catch (_: Exception) {
            // ignore
        }

        return extractPaletteFromGenerator(track.id)
    }

    fun extractPaletteFromBitmap(bitmap: Bitmap): AuraPalette {
        try {
            val scaledBitmap = bitmap.scale(64, 64, false)
            val colors = mutableListOf<Int>()
            for (y in 0 until 64 step 2) {
                for (x in 0 until 64 step 2) {
                    colors.add(scaledBitmap[x, y])
                }
            }
            
            var dominantColorInt = AndroidColor.GREEN // Default fallback
            val colorCounts = mutableMapOf<Int, Int>()
            
            for (color in colors) {
                if (AndroidColor.alpha(color) < 200) continue // skip transparent
                // Quantize colors to reduce noise
                val r = (AndroidColor.red(color) / 16) * 16
                val g = (AndroidColor.green(color) / 16) * 16
                val b = (AndroidColor.blue(color) / 16) * 16
                val quantized = AndroidColor.rgb(r, g, b)
                colorCounts[quantized] = (colorCounts[quantized] ?: 0) + 1
            }
            
            if (colorCounts.isNotEmpty()) {
                dominantColorInt = colorCounts.maxByOrNull { it.value }?.key ?: dominantColorInt
            }

            // Convert android.graphics.Color to compose.ui.graphics.Color
            val dom = Color(dominantColorInt)
            
            // Now synthesize the specialized Aura neon-themed palette!
            val hsv = FloatArray(3)
            AndroidColor.colorToHSV(dominantColorInt, hsv)
            
            val h = hsv[0] // 0 to 360
            
            // Aura Theme Specs:
            val darkBgHsv = floatArrayOf(h, 0.9f, 0.05f)
            val darkBackground = Color(AndroidColor.HSVToColor(darkBgHsv))

            val neonAccentHsv = floatArrayOf(h, 1.0f, 1.0f)
            val neonAccent = Color(AndroidColor.HSVToColor(neonAccentHsv))

            val screenBacklightHsv = floatArrayOf(h, 0.85f, 0.25f)
            val screenBacklight = Color(AndroidColor.HSVToColor(screenBacklightHsv))

            val complementaryHue = (h + 120f) % 360f
            val secAccentHsv = floatArrayOf(complementaryHue, 1.0f, 1.0f)
            val secondaryAccent = Color(AndroidColor.HSVToColor(secAccentHsv))

            return AuraPalette(
                dominant = dom,
                neonAccent = neonAccent,
                screenBacklight = screenBacklight,
                darkBackground = darkBackground,
                secondaryAccent = secondaryAccent
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return extractPaletteFromGenerator(1)
        }
    }

    fun extractPaletteFromGenerator(trackId: Int): AuraPalette {
        // Create an in-memory bitmap (thin size 64x64 for lightning-fast scanning)
        val bitmap = createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }

        // Draw the procedural artwork onto the bitmap canvas based on trackId
        drawProceduralArt(canvas, paint, trackId, 64)

        // Extract pixel colors
        val colors = mutableListOf<Int>()
        for (y in 0 until 64 step 2) {
            for (x in 0 until 64 step 2) {
                colors.add(bitmap.getPixel(x, y))
            }
        }

        // Run extraction logic
        var dominantColorInt = AndroidColor.GREEN // Default fallback
        val colorCounts = mutableMapOf<Int, Int>()
        
        // Find most frequent color (by grouping slightly)
        for (color in colors) {
            if (AndroidColor.alpha(color) < 200) continue // skip transparent
            // Quantize colors to reduce noise
            val r = (AndroidColor.red(color) / 16) * 16
            val g = (AndroidColor.green(color) / 16) * 16
            val b = (AndroidColor.blue(color) / 16) * 16
            val quantized = AndroidColor.rgb(r, g, b)
            colorCounts[quantized] = (colorCounts[quantized] ?: 0) + 1
        }
        
        // Return most popular color or fallback
        if (colorCounts.isNotEmpty()) {
            dominantColorInt = colorCounts.maxByOrNull { it.value }?.key ?: dominantColorInt
        }

        // Convert android.graphics.Color to compose.ui.graphics.Color
        val dom = Color(dominantColorInt)
        
        // Now synthesize the specialized Aura neon-themed palette!
        // We convert to HSV to construct beautifully tuned dark backgrounds & premium high-contrast neon accents
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(dominantColorInt, hsv)
        
        val h = hsv[0] // 0 to 360

        // Aura Theme Specs:
        // 1. Dark Background: Deeply saturated but very dark of the dominant hue
        val darkBgHsv = floatArrayOf(h, 0.9f, 0.05f)
        val darkBackground = Color(AndroidColor.HSVToColor(darkBgHsv))

        // 2. Neon Accent: High brightness, high saturation of dominant hue
        val neonAccentHsv = floatArrayOf(h, 1.0f, 1.0f)
        val neonAccent = Color(AndroidColor.HSVToColor(neonAccentHsv))

        // 3. Screen Backlight: Medium brightness, glowing background for our LCD display
        val screenBacklightHsv = floatArrayOf(h, 0.85f, 0.25f)
        val screenBacklight = Color(AndroidColor.HSVToColor(screenBacklightHsv))

        // 4. Secondary Accent: Offset hue by 120 (triadic color wheel complement) for awesome dual color contrast (Winamp style!)
        val complementaryHue = (h + 120f) % 360f
        val secAccentHsv = floatArrayOf(complementaryHue, 1.0f, 1.0f)
        val secondaryAccent = Color(AndroidColor.HSVToColor(secAccentHsv))

        return AuraPalette(
            dominant = dom,
            neonAccent = neonAccent,
            screenBacklight = screenBacklight,
            darkBackground = darkBackground,
            secondaryAccent = secondaryAccent
        )
    }

    private fun drawProceduralArt(canvas: Canvas, paint: Paint, trackId: Int, @Suppress("SameParameterValue") size: Int) {
        val center = size / 2f
        canvas.drawColor(AndroidColor.BLACK) // default dark background

        when (trackId) {
            1 -> {
                // Cosmic Jamiroquai - Green-violet theme
                paint.color = AndroidColor.rgb(0, 255, 127) // Neon Green
                paint.style = Paint.Style.FILL
                canvas.drawCircle(center, center, center * 0.7f, paint)
                paint.color = AndroidColor.rgb(186, 85, 211) // Orchid Purple
                canvas.drawCircle(center, center, center * 0.4f, paint)
                paint.color = AndroidColor.rgb(0, 255, 255) // Cyan ring
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                canvas.drawCircle(center, center, center * 0.85f, paint)
            }
            2 -> {
                // Behind Blue Eyes - Cyber Blue theme
                paint.color = AndroidColor.rgb(0, 191, 255) // Deep Sky Blue
                paint.style = Paint.Style.FILL
                canvas.drawRect(size * 0.2f, size * 0.2f, size * 0.8f, size * 0.8f, paint)
                paint.color = AndroidColor.rgb(255, 0, 128) // Neon Pink
                canvas.drawLine(0f, 0f, size.toFloat(), size.toFloat(), paint)
                canvas.drawLine(0f, size.toFloat(), size.toFloat(), 0f, paint)
            }
            3 -> {
                // Stan - Amber rust rain theme
                paint.color = AndroidColor.rgb(255, 140, 0) // Dark Orange / Amber
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 6f
                val path = Path().apply {
                    moveTo(0f, size * 0.5f)
                    lineTo(size * 0.3f, size * 0.7f)
                    lineTo(size * 0.6f, size * 0.3f)
                    lineTo(size.toFloat(), size * 0.5f)
                }
                canvas.drawPath(path, paint)
                paint.style = Paint.Style.FILL
                paint.color = AndroidColor.rgb(222, 184, 135) // Rust
                canvas.drawCircle(center, center, 8f, paint)
            }
            4 -> {
                // Numb - Atomic Red-magenta
                paint.color = AndroidColor.RED
                paint.style = Paint.Style.FILL
                canvas.drawCircle(center, center, center * 0.75f, paint)
                paint.color = AndroidColor.rgb(139, 0, 139) // Dark Magenta
                canvas.drawRect(size * 0.3f, size * 0.3f, size * 0.7f, size * 0.7f, paint)
            }
            5 -> {
                // Voodoo People - Hazardous Lime/Orange
                paint.color = AndroidColor.rgb(57, 255, 20) // Neon Lime
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f
                canvas.drawCircle(center, center, center * 0.5f, paint)
                paint.color = AndroidColor.rgb(255, 69, 0) // Orange-red
                paint.style = Paint.Style.FILL
                canvas.drawRect(0f, size * 0.4f, size.toFloat(), size * 0.6f, paint)
            }
            else -> {
                // Perfect Blue - Sunset Purple/Gold theme
                paint.color = AndroidColor.rgb(128, 0, 128) // Purple
                paint.style = Paint.Style.FILL
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                paint.color = AndroidColor.rgb(255, 215, 0) // Gold Sun
                canvas.drawCircle(center, center, center * 0.5f, paint)
            }
        }
    }
}
