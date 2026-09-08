package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.basicMarquee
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
import com.example.ui.theme.LocalAuraColors
import com.example.util.AuraPalette
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.sin

@Composable
fun LcdDisplay(
    track: Track,
    isPlaying: Boolean,
    currentTimeSec: Int,
    visualizerBars: StateFlow<List<Float>>,
    isHighGain: Boolean,
    eqEnabled: Boolean,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val auraPalette = LocalAuraColors.current
    val elapsedMinutes = currentTimeSec / 60
    val elapsedSeconds = currentTimeSec % 60
    val timerStr = String.format("%02d:%02d", elapsedMinutes, elapsedSeconds)
    val totalStr = track.durationFormatted

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black)
            .border(2.dp, auraPalette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(10.dp)
    ) {
        // LCD Glass Effect
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            auraPalette.lcdGlow.copy(alpha = 0.3f),
                            auraPalette.lcdGlow.copy(alpha = 0.1f)
                        )
                    )
                )
                .border(1.dp, auraPalette.lcdGlow.copy(alpha = 0.2f), RoundedCornerShape(3.dp))
                .padding(10.dp)
        ) {
            // TOP STATUS LINE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusIndicator(text = "PLAYING", active = isPlaying, color = auraPalette.lcdText)
                    StatusIndicator(text = "HI-GAIN", active = isHighGain, color = auraPalette.lcdText)
                    StatusIndicator(text = "EQ ON", active = eqEnabled, color = auraPalette.lcdText)
                }

                Text(
                    text = "${track.bitrate} // ${track.codec}".uppercase(),
                    color = auraPalette.lcdText.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // MAIN DATA BLOCK (PSP STYLE)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = timerStr,
                        color = auraPalette.lcdText,
                        fontSize = 38.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = "ELAPSED TIME / TOTAL $totalStr",
                        color = auraPalette.lcdText.copy(alpha = 0.6f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // RIGHT INFO HUD (LCD Screen inside LCD)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp)
                        .heightIn(min = 44.dp)
                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
                        .border(1.dp, auraPalette.neonAccent.copy(alpha = 0.2f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = track.title.uppercase(),
                            color = auraPalette.lcdText,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Text(
                            text = "${track.artist} - Device Audio".uppercase(),
                            color = auraPalette.lcdText.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // TECHNICAL SPEC BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(1.dp))
                    .padding(vertical = 4.dp, horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TechnicalStat(label = "RATE", value = track.sampleRate, color = auraPalette.lcdText)
                TechnicalStat(label = "BITS", value = track.bitDepth, color = auraPalette.lcdText)
                TechnicalStat(label = "SIZE", value = track.fileSize, color = auraPalette.lcdText)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // ANALYZER MODULE
        AnalyzerModule(
            visualizerBars = visualizerBars,
            neonAccent = auraPalette.neonAccent,
            secondaryAccent = auraPalette.secondaryAccent
        )
    }
}

@Composable
fun AnalyzerModule(visualizerBars: StateFlow<List<Float>>, neonAccent: Color, secondaryAccent: Color) {
    val bars by visualizerBars.collectAsState()
    val barCount = bars.size
    val peaks = remember { mutableStateListOf<Float>().apply { if (isEmpty()) addAll(List(barCount) { 0f }) } }
    
    LaunchedEffect(bars) {
        for (i in 0 until barCount) {
            val currentVal = bars[i]
            if (currentVal > peaks[i]) {
                peaks[i] = currentVal
            } else {
                peaks[i] = (peaks[i] - 0.03f).coerceAtLeast(currentVal)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(Color.Black)
            .border(0.5.dp, neonAccent.copy(alpha = 0.2f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp)) {
            val gridW = size.width
            val gridH = size.height

            // Grid lines
            val vLines = 12
            val hLines = 4
            for (i in 1..vLines) {
                val lx = (gridW / (vLines + 1)) * i
                drawLine(neonAccent.copy(alpha = 0.05f), Offset(lx, 0f), Offset(lx, gridH), 1f)
            }
            for (i in 1..hLines) {
                val ly = (gridH / (hLines + 1)) * i
                drawLine(neonAccent.copy(alpha = 0.05f), Offset(0f, ly), Offset(gridW, ly), 1f)
            }

            if (barCount == 0) return@Canvas
            val spacing = 4f
            val singleBarWidth = (gridW - (spacing * (barCount + 1))) / barCount

            for (i in 0 until barCount) {
                val rawHeight = bars[i]
                val peakVal = peaks[i]
                val barHeight = rawHeight * (gridH - 4f)
                val xPos = spacing + i * (singleBarWidth + spacing)

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(secondaryAccent, neonAccent)),
                    topLeft = Offset(xPos, gridH - barHeight),
                    size = Size(singleBarWidth, barHeight),
                    cornerRadius = CornerRadius(1f, 1f)
                )

                // Decay peak
                val peakY = gridH - (peakVal * (gridH - 4f))
                drawLine(secondaryAccent, Offset(xPos, peakY), Offset(xPos + singleBarWidth, peakY), 2.5f)
            }
        }
    }
}

@Composable
fun StatusIndicator(text: String, active: Boolean, color: Color) {
    Box(
        modifier = Modifier
            .background(Color.Black, RoundedCornerShape(2.dp))
            .border(1.dp, if (active) color else Color.DarkGray, RoundedCornerShape(2.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = if (active) color else Color.DarkGray,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun TechnicalStat(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = "$label:", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = value.uppercase(), color = color, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
}
