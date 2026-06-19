package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Track
import com.example.util.AuraPalette
import kotlin.math.sin

@Composable
fun LcdDisplay(
    track: Track,
    isPlaying: Boolean,
    currentTimeSec: Int,
    visualizerBars: List<Float>,
    isHighGain: Boolean,
    eqEnabled: Boolean,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    // Left & Right timer calculations
    val elapsedMinutes = currentTimeSec / 60
    val elapsedSeconds = currentTimeSec % 60
    val timerStr = String.format("%02d:%02d", elapsedMinutes, elapsedSeconds)
    val totalStr = track.durationFormatted

    // Custom ticker animation for scrolling track title
    val infiniteTransition = rememberInfiniteTransition(label = "ticker")
    val scrollOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -300f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offset"
    )

    // Store peaks for each visualizer bar for authentic physical decay
    val barCount = visualizerBars.size
    val peaks = remember { mutableStateListOf<Float>().apply { addAll(List(barCount) { 0f }) } }
    
    LaunchedEffect(visualizerBars) {
        for (i in 0 until barCount) {
            val currentVal = visualizerBars[i]
            if (currentVal > peaks[i]) {
                peaks[i] = currentVal
            } else {
                // Slowly decay peak
                peaks[i] = (peaks[i] - 0.03f).coerceAtLeast(currentVal)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0F0F13))
            .border(2.dp, palette.neonAccent.copy(alpha = 0.61f), RoundedCornerShape(6.dp))
            .padding(10.dp)
            .testTag("lcd_display_module")
    ) {
        // Inner Backlight Glass screen container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.screenBacklight.copy(alpha = 0.55f),
                            palette.screenBacklight.copy(alpha = 0.20f)
                        )
                    )
                )
                .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                .padding(8.dp)
        ) {
            // Segment 1: Header Ticker, Technical audio specs, and Mode indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Audio Quality Tags (resembling typical Y2K tape/audio system indicators)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isPlaying) palette.neonAccent else Color.DarkGray,
                                shape = RoundedCornerShape(2.dp)
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PLAYING",
                            color = Color.Black,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isHighGain) palette.secondaryAccent else Color.DarkGray,
                                shape = RoundedCornerShape(2.dp)
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "HI-GAIN",
                            color = Color.Black,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(
                                color = if (eqEnabled) palette.neonAccent else Color.DarkGray,
                                shape = RoundedCornerShape(2.dp)
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "EQ ON",
                            color = Color.Black,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // FLAC Bitrate specs digital reading
                Text(
                    text = "${track.bitrate} // DIRECT FLAC",
                    color = palette.neonAccent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Main Digital timer row & scrolling track title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Glowy green LCD Segment Timer
                Column {
                    Text(
                        text = timerStr,
                        color = palette.neonAccent,
                        fontSize = 32.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.testTag("digital_clock_display")
                    )
                    Text(
                        text = "ELAPSED TIME / TOTAL $totalStr",
                        color = palette.neonAccent.copy(alpha = 0.7f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Ticker display for track info
                Box(
                    modifier = Modifier
                        .width(180.dp)
                        .height(38.dp)
                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
                        .border(1.dp, palette.neonAccent.copy(alpha = 0.2f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${track.artist} - ${track.genre}",
                            color = palette.neonAccent.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Physical stats bar: File size, Sampling rate, resolution
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
                    .padding(vertical = 4.dp, horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "RATE: ${track.sampleRate}",
                    color = palette.neonAccent.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "BITS: ${track.bitDepth}",
                    color = palette.neonAccent.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "SIZE: ${track.fileSize}",
                    color = palette.neonAccent.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Segment 2: Glowing horizontal frequency spectrum visualizer analyzer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(Color.Black)
                .border(1.dp, palette.neonAccent.copy(alpha = 0.2f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridW = size.width
                val gridH = size.height

                // Write static retro grid backing lines
                val verticalLines = 12
                val horizontalLines = 4

                for (i in 1..verticalLines) {
                    val lx = (gridW / (verticalLines + 1)) * i
                    drawLine(
                        color = palette.neonAccent.copy(alpha = 0.08f),
                        start = Offset(lx, 0f),
                        end = Offset(lx, gridH),
                        strokeWidth = 1f
                    )
                }

                for (i in 1..horizontalLines) {
                    val ly = (gridH / (horizontalLines + 1)) * i
                    drawLine(
                        color = palette.neonAccent.copy(alpha = 0.08f),
                        start = Offset(0f, ly),
                        end = Offset(gridW, ly),
                        strokeWidth = 1f
                    )
                }

                // Bar layout measurements
                val spacing = 5f
                val barCountReal = visualizerBars.size
                val singleBarWidth = (gridW - (spacing * (barCountReal + 1))) / barCountReal

                for (i in 0 until barCountReal) {
                    val rawHeight = visualizerBars[i]
                    val peakVal = peaks[i]

                    val barHeight = rawHeight * (gridH - 4f)
                    val xPos = spacing + i * (singleBarWidth + spacing)

                    // Draw actual sound frequency bar
                    // Winamp skins style: color gradient transitions from Dynamic Dominant to secondary accents!
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                palette.secondaryAccent,
                                palette.neonAccent
                            )
                        ),
                        topLeft = Offset(xPos, gridH - barHeight),
                        size = Size(singleBarWidth, barHeight),
                        cornerRadius = CornerRadius(2f, 2f)
                    )

                    // Peak line indicator that decays slowly
                    val peakY = gridH - (peakVal * (gridH - 4f))
                    drawLine(
                        color = palette.secondaryAccent,
                        start = Offset(xPos, peakY),
                        end = Offset(xPos + singleBarWidth, peakY),
                        strokeWidth = 2.5f
                    )
                }
            }
        }
    }
}
