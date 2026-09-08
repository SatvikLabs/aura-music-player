package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.ui.theme.LocalAuraColors
import com.example.util.AuraPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AlbumArtDeck(
    track: Track,
    isPlaying: Boolean,
    progress: Float, // Playback progress fraction (0.0 to 1.0)
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val auraPalette = LocalAuraColors.current
    // Continuous rotation animation for gears
    val infiniteTransition = rememberInfiniteTransition()
    val rotationAngleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gear_angle"
    )

    val context = androidx.compose.ui.platform.LocalContext.current
    var albumArtModel by remember(track) { mutableStateOf<Any?>(null) }
    LaunchedEffect(track) {
        withContext(Dispatchers.IO) {
            val cacheFile = java.io.File(context.cacheDir, "album_art_${track.id}.jpg")
            albumArtModel = if (cacheFile.exists()) {
                cacheFile
            } else if (track.albumId != null && track.albumId > 0L) {
                android.content.ContentUris.withAppendedId(
                    android.net.Uri.parse("content://media/external/audio/albumart"),
                    track.albumId
                )
            } else {
                null
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(listOf(auraPalette.chassisStart, auraPalette.chassisEnd)))
            .border(2.dp, auraPalette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(12.dp)
            .testTag("album_art_deck"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left portion: Technical Retro Walkman readings
        Column(
            modifier = Modifier.weight(0.32f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "AURA DECK [S1]",
                color = auraPalette.neonAccent,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            TechnicalGauge(label = "IEM COMPATIBLE", status = "IMPEDANCE: 16Ω", color = auraPalette.neonAccent)
            TechnicalGauge(label = "DAC CONVERSION", status = "MQA BYPASS", color = auraPalette.screenBacklight.copy(alpha = 1.0f))
            TechnicalGauge(label = "BIAS OPTIMIZER", status = "CrO2 TYPE II", color = auraPalette.secondaryAccent)

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Y2K METAL BIAS",
                color = Color.White.copy(alpha = 0.3f),
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Right portion: Skeuomorphic Cassette Tape
        Box(
            modifier = Modifier
                .weight(0.68f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("cassette_tape_canvas")
            ) {
                val canvasW = size.width
                val canvasH = size.height

                // Cassette dimensions (focused horizontal layout)
                val tapeW = canvasW * 0.95f
                val tapeH = tapeW * 0.60f
                val leftX = (canvasW - tapeW) / 2f
                val topY = (canvasH - tapeH) / 2f

                // 1. Cassette Outer Body Shell (Dark grey plastic bevel look)
                val shellBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF2C2C35), Color(0xFF131317)),
                    startY = topY,
                    endY = topY + tapeH
                )
                drawRoundRect(
                    brush = shellBrush,
                    topLeft = Offset(leftX, topY),
                    size = Size(tapeW, tapeH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Bezel outer glowing line
                drawRoundRect(
                    color = auraPalette.neonAccent.copy(alpha = 0.35f),
                    topLeft = Offset(leftX, topY),
                    size = Size(tapeW, tapeH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )

                // Corner Screws (Classic physical cassette details)
                val screwRadius = 3.dp.toPx()
                val inset = 8.dp.toPx()
                val screwColor = Color(0xFF8E8E93)
                drawCircle(screwColor, screwRadius, Offset(leftX + inset, topY + inset))
                drawCircle(screwColor, screwRadius, Offset(leftX + tapeW - inset, topY + inset))
                drawCircle(screwColor, screwRadius, Offset(leftX + inset, topY + tapeH - inset))
                drawCircle(screwColor, screwRadius, Offset(leftX + tapeW - inset, topY + tapeH - inset))

                // 2. Trapezoid Tape Exposed Block at the bottom
                val trapezoidPath = Path().apply {
                    val trapW1 = tapeW * 0.55f
                    val trapW2 = tapeW * 0.45f
                    val trapY1 = topY + tapeH - 12.dp.toPx()
                    val trapY2 = topY + tapeH
                    moveTo(leftX + (tapeW - trapW1) / 2f, trapY1)
                    lineTo(leftX + (tapeW + trapW1) / 2f, trapY1)
                    lineTo(leftX + (tapeW + trapW2) / 2f, trapY2)
                    lineTo(leftX + (tapeW - trapW2) / 2f, trapY2)
                    close()
                }
                drawPath(trapezoidPath, Color(0xFF131317))
                drawPath(trapezoidPath, auraPalette.neonAccent.copy(alpha = 0.3f), style = Stroke(width = 1.5.dp.toPx()))

                // Exposed tape line in bottom holes
                val exposedTapeY = topY + tapeH - 6.dp.toPx()
                drawLine(
                    color = Color(0xFF382315), // Exposed brown magnetic tape line
                    start = Offset(leftX + tapeW * 0.35f, exposedTapeY),
                    end = Offset(leftX + tapeW * 0.65f, exposedTapeY),
                    strokeWidth = 3.dp.toPx()
                )

                // 3. Central Tape Window (Label area)
                val labelW = tapeW * 0.85f
                val labelH = tapeH * 0.65f
                val labelX = leftX + (tapeW - labelW) / 2f
                val labelY = topY + (tapeH - labelH) / 3f
                drawRoundRect(
                    color = Color(0xFF2C2C35), // Beige/Gray label sticker
                    topLeft = Offset(labelX, labelY),
                    size = Size(labelW, labelH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )

                // Center clear glass viewport (Window)
                val windowW = labelW * 0.42f
                val windowH = labelH * 0.45f
                // Shift window slightly to the right to make space for album art on the left
                val windowX = labelX + labelW * 0.50f
                val windowY = labelY + (labelH - windowH) / 2f
                drawRoundRect(
                    color = Color(0xFF0F0F13), // dark cassette interior
                    topLeft = Offset(windowX, windowY),
                    size = Size(windowW, windowH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    color = auraPalette.neonAccent.copy(alpha = 0.25f),
                    topLeft = Offset(windowX, windowY),
                    size = Size(windowW, windowH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )

                // 4. Dynamic Magnetic Tape Reels (winding spools inside window)
                val leftSpoolX = windowX + windowW * 0.28f
                val rightSpoolX = windowX + windowW * 0.72f
                val spoolY = windowY + windowH * 0.5f

                val hubR = 11.dp.toPx() // base plastic hub radius
                val minTapeR = 13.dp.toPx()
                val maxTapeR = 21.dp.toPx()

                // Tape thickness updates progress
                val leftTapeR = minTapeR + (1f - progress) * (maxTapeR - minTapeR)
                val rightTapeR = minTapeR + progress * (maxTapeR - minTapeR)

                // Draw brown tape layers around hubs
                drawCircle(Color(0xFF382315), leftTapeR, Offset(leftSpoolX, spoolY))
                drawCircle(Color(0xFF382315), rightTapeR, Offset(rightSpoolX, spoolY))

                // Hub outlines
                drawCircle(Color(0xFF8E8E93), hubR, Offset(leftSpoolX, spoolY))
                drawCircle(Color(0xFF8E8E93), hubR, Offset(rightSpoolX, spoolY))

                // Left Spool gear teeth (rotating)
                val currentRotation = if (isPlaying) rotationAngleState.value else 0f
                rotate(degrees = currentRotation, pivot = Offset(leftSpoolX, spoolY)) {
                    drawCircle(Color.Black, hubR * 0.5f, Offset(leftSpoolX, spoolY))
                    // Gear teeth marks
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((i * 60).toDouble())
                        val tx = leftSpoolX + cos(angle).toFloat() * (hubR * 0.75f)
                        val ty = spoolY + sin(angle).toFloat() * (hubR * 0.75f)
                        drawCircle(Color.White, 1.5.dp.toPx(), Offset(tx, ty))
                    }
                }

                // Right Spool gear teeth (rotating)
                rotate(degrees = currentRotation, pivot = Offset(rightSpoolX, spoolY)) {
                    drawCircle(Color.Black, hubR * 0.5f, Offset(rightSpoolX, spoolY))
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((i * 60).toDouble())
                        val tx = rightSpoolX + cos(angle).toFloat() * (hubR * 0.75f)
                        val ty = spoolY + sin(angle).toFloat() * (hubR * 0.75f)
                        drawCircle(Color.White, 1.5.dp.toPx(), Offset(tx, ty))
                    }
                }

                // Window ticks (Tape progress markers: 100...50...0)
                val textCol = auraPalette.neonAccent.copy(alpha = 0.5f)
                val lineH = 3.dp.toPx()
                drawLine(textCol, Offset(windowX + windowW * 0.5f, windowY + 2.dp.toPx()), Offset(windowX + windowW * 0.5f, windowY + 2.dp.toPx() + lineH), 1.5f)
                drawLine(textCol, Offset(windowX + windowW * 0.35f, windowY + 2.dp.toPx()), Offset(windowX + windowW * 0.35f, windowY + 2.dp.toPx() + lineH), 1.5f)
                drawLine(textCol, Offset(windowX + windowW * 0.65f, windowY + 2.dp.toPx()), Offset(windowX + windowW * 0.65f, windowY + 2.dp.toPx() + lineH), 1.5f)
            }

            // 5. Album Art Sticker on the left side of the label
            if (albumArtModel != null) {
                AsyncImage(
                    model = albumArtModel,
                    contentDescription = "Album art cassette sticker",
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 18.dp)
                        .size(54.dp)
                        .border(1.dp, auraPalette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
                )
            } else {
                // Placeholder geometric art if no album art
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 18.dp)
                        .size(54.dp)
                        .background(auraPalette.darkBackground)
                        .border(1.dp, auraPalette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(2.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("AURA", color = auraPalette.neonAccent, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TechnicalGauge(label: String, status: String, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 7.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = status,
            color = color,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        // Simulated green/orange micro led bar
        Box(
            modifier = Modifier
                .width(60.dp)
                .height(5.dp)
                .background(Color.Black, RoundedCornerShape(1.dp))
                .border(0.5.dp, color.copy(alpha = 0.2f), RoundedCornerShape(1.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.7f)
                    .background(color)
            )
        }
    }
}
