package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.util.AuraPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuraCrtContainer(
    palette: AuraPalette,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // Phase states for pausable animated XMB-style background wave
    var phase1 by remember { mutableStateOf(0f) }
    var phase2 by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var lastTime = System.currentTimeMillis()
            while (true) {
                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now

                phase1 = (phase1 + (delta / 18000f) * (2f * Math.PI.toFloat())) % (2f * Math.PI.toFloat())
                phase2 = (phase2 + (delta / 26000f) * (2f * Math.PI.toFloat())) % (2f * Math.PI.toFloat())

                kotlinx.coroutines.delay(20) // target ~50fps for battery efficiency
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.darkBackground)
    ) {
        // 1. Ambient Dynamic Glow & Pausable XMB Wave Ribbons
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerY = height * 0.5f

            // Dynamic background radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.screenBacklight.copy(alpha = 0.3f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.8f, height * 0.15f),
                    radius = width * 0.75f
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondaryAccent.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.15f, height * 0.85f),
                    radius = width * 0.7f
                )
            )

            // Wave Ribbon 1 (Dominant neon accent color)
            val wavePath1 = Path()
            wavePath1.moveTo(0f, centerY)
            for (px in 0..width.toInt() step 8) {
                val x = px.toFloat()
                val angle = (x / width) * 2f * Math.PI.toFloat() + phase1
                val y = centerY + sin(angle) * (height * 0.08f) + sin(angle * 2.2f) * (height * 0.02f)
                wavePath1.lineTo(x, y)
            }
            drawPath(
                path = wavePath1,
                color = palette.neonAccent.copy(alpha = 0.1f),
                style = Stroke(width = 6.dp.toPx())
            )

            // Wave Ribbon 2 (Secondary accent color, crossing curve)
            val wavePath2 = Path()
            wavePath2.moveTo(0f, centerY + 40f)
            for (px in 0..width.toInt() step 8) {
                val x = px.toFloat()
                val angle = (x / width) * 2.5f * Math.PI.toFloat() - phase2
                val y = (centerY + 30f) + cos(angle) * (height * 0.06f) + sin(angle * 1.5f) * (height * 0.015f)
                wavePath2.lineTo(x, y)
            }
            drawPath(
                path = wavePath2,
                color = palette.secondaryAccent.copy(alpha = 0.06f),
                style = Stroke(width = 4.dp.toPx())
            )
        }

        // 2. Main content layer
        content()

        // 3. CRT Scanline & Optimized Dot Mesh Grid Overlay
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val width = size.width
            val height = size.height

            // Thin horizontal retro scanlines
            val scanlineStep = 8f
            var y = 0f
            while (y < height) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.12f),
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 1.5f
                )
                y += scanlineStep
            }

            // High-tech matrix optimized mesh lines instead of heavy dot loops
            val gridSize = 40f
            var gx = 0f
            while (gx < width) {
                drawLine(
                    color = palette.neonAccent.copy(alpha = 0.015f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, height),
                    strokeWidth = 1f
                )
                gx += gridSize
            }

            var gy2 = 0f
            while (gy2 < height) {
                drawLine(
                    color = palette.neonAccent.copy(alpha = 0.015f),
                    start = Offset(0f, gy2),
                    end = Offset(width, gy2),
                    strokeWidth = 1f
                )
                gy2 += gridSize
            }
        }
    }
}
