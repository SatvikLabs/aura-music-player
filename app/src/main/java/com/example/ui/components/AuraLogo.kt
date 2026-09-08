package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAuraColors
import com.example.util.AuraPalette

@Composable
fun AuraLogo(
    palette: AuraPalette,
    modifier: Modifier = Modifier,
    isPulsing: Boolean = false
) {
    val auraPalette = LocalAuraColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by if (isPulsing) {
        infiniteTransition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )
    } else {
        rememberUpdatedState(1.0f)
    }

    val rotationAngle by if (isPulsing) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(25000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotation"
        )
    } else {
        rememberUpdatedState(0f)
    }

    Canvas(
        modifier = modifier
            .size(100.dp)
    ) {
        val w = size.width
        val h = size.height
        val center = androidx.compose.ui.geometry.Offset(w / 2f, h / 2f)
        val radius = (w / 2f) * 0.85f * pulseScale

        // Draw Outer orbit glowing ring with gradient
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    auraPalette.neonAccent.copy(alpha = 0.8f),
                    auraPalette.screenBacklight.copy(alpha = 0.8f),
                    auraPalette.neonAccent.copy(alpha = 0.8f)
                ),
                center = center
            ),
            radius = radius,
            style = Stroke(width = 3f, cap = StrokeCap.Round)
        )

        // Draw inner electronic audio track bars
        val barCount = 12
        for (i in 0 until barCount) {
            val angleDeg = (360f / barCount) * i + rotationAngle
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val cos = Math.cos(angleRad).toFloat()
            val sin = Math.sin(angleRad).toFloat()

            val tickLength = 6f + (if (isPulsing) (i % 3) * 3f else 0f)
            val pStart = androidx.compose.ui.geometry.Offset(
                center.x + (radius - 12f) * cos,
                center.y + (radius - 12f) * sin
            )
            val pEnd = androidx.compose.ui.geometry.Offset(
                center.x + (radius - 12f) * cos - tickLength * cos,
                center.y + (radius - 12f) * sin - tickLength * sin
            )

            drawLine(
                color = auraPalette.screenBacklight.copy(alpha = 0.6f),
                start = pStart,
                end = pEnd,
                strokeWidth = 2f
            )
        }

        // Draw stylized "A" inside as sound wave triangle path
        val path = Path().apply {
            moveTo(center.x, center.y - radius * 0.5f) // top vertex
            lineTo(center.x - radius * 0.4f, center.y + radius * 0.4f) // bottom left
            lineTo(center.x - radius * 0.15f, center.y + radius * 0.15f) // inner bend
            lineTo(center.x + radius * 0.15f, center.y + radius * 0.15f) // cross bar
            lineTo(center.x + radius * 0.4f, center.y + radius * 0.4f) // bottom right
            close()
        }

        drawPath(
            path = path,
            color = auraPalette.neonAccent,
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )

        // Additional digital sound lines
        drawLine(
            color = auraPalette.screenBacklight,
            start = androidx.compose.ui.geometry.Offset(center.x - radius * 0.15f, center.y + radius * 0.15f),
            end = androidx.compose.ui.geometry.Offset(center.x + radius * 0.15f, center.y + radius * 0.15f),
            strokeWidth = 2.5f
        )
    }
}
