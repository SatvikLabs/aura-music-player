package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RepeatMode
import com.example.ui.theme.LocalAuraColors
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState
import kotlinx.coroutines.flow.StateFlow

@Composable
fun AuraNowPlayingTab(
    uiState: PlayerUiState,
    visualizerBars: StateFlow<List<Float>>,
    onPlayPauseToggle: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Int) -> Unit,
    onHighGainToggle: () -> Unit,
    onEqToggle: () -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    palette: AuraPalette,
    onQueueClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    val auraPalette = LocalAuraColors.current
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // LCD Hardware Matrix display
        LcdDisplay(
            track = uiState.currentTrack,
            isPlaying = uiState.isPlaying,
            currentTimeSec = uiState.currentProgSeconds,
            visualizerBars = visualizerBars,
            isHighGain = uiState.isHighGain,
            eqEnabled = uiState.eqEnabled,
            palette = auraPalette
        )

        val progressNorm = if (uiState.durationSeconds > 0) {
            uiState.currentProgSeconds.toFloat() / uiState.durationSeconds
        } else 0f

        // Animated Smooth Progress for the UI (prevents jumps)
        val smoothProgress by animateFloatAsState(
            targetValue = progressNorm,
            animationSpec = tween(250, easing = LinearEasing),
            label = "progress"
        )

        // Album art panel with Crossfade transition
        Box(modifier = Modifier.height(180.dp), contentAlignment = Alignment.Center) {
            Crossfade(targetState = uiState.currentTrack, label = "art_fade") { track ->
                AlbumArtDeck(
                    track = track,
                    isPlaying = uiState.isPlaying,
                    progress = smoothProgress,
                    palette = palette,
                    modifier = Modifier.fillMaxHeight()
                )
            }
        }

        // SEEK PROGRESS CONTROL BAR (HUD STYLE)
        AuraFrame(
            modifier = Modifier.fillMaxWidth(),
            borderColor = auraPalette.neonAccent.copy(alpha = 0.3f),
            borderWidth = 1.dp,
            padding = 10.dp
        ) {
            var sliderWidth by remember { mutableIntStateOf(0) }
            var isDragging by remember { mutableStateOf(false) }
            var dragProgress by remember { mutableFloatStateOf(0f) }

            val displayProgress = if (isDragging) dragProgress else smoothProgress
            val displaySeconds = if (isDragging) (dragProgress * uiState.durationSeconds).toInt() else uiState.currentProgSeconds

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(java.util.Locale.US, "%02d:%02d", displaySeconds / 60, displaySeconds % 60),
                    color = auraPalette.neonAccent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "HARDWARE BITSTREAM PROGRESS",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Text(
                    text = uiState.currentTrack.durationFormatted,
                    color = auraPalette.neonAccent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .onGloballyPositioned { coordinates -> sliderWidth = coordinates.size.width }
                    .pointerInput(uiState.durationSeconds) {
                        detectTapGestures { offset ->
                            if (sliderWidth > 0 && uiState.durationSeconds > 0) {
                                val fraction = (offset.x / sliderWidth).coerceIn(0f, 1f)
                                onSeek((fraction * uiState.durationSeconds).toInt())
                            }
                        }
                    }
                    .pointerInput(uiState.durationSeconds) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (sliderWidth > 0 && uiState.durationSeconds > 0) {
                                    isDragging = true
                                    dragProgress = (offset.x / sliderWidth).coerceIn(0f, 1f)
                                }
                            },
                            onDragEnd = {
                                if (isDragging) {
                                    onSeek((dragProgress * uiState.durationSeconds).toInt())
                                    isDragging = false
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                            },
                            onDrag = { change, _ ->
                                if (isDragging && sliderWidth > 0) {
                                    dragProgress = (change.position.x / sliderWidth).coerceIn(0f, 1f)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                // Background Track with vertical segments
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // 1. Progress Fill (The actual "bar" you see moving)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(auraPalette.secondaryAccent.copy(alpha = 0.4f), auraPalette.neonAccent.copy(alpha = 0.6f))
                        ),
                        size = Size(w * displayProgress, h)
                    )

                    // 2. Mid-line
                    drawLine(
                        color = Color.White.copy(alpha = 0.1f),
                        start = Offset(0f, h / 2),
                        end = Offset(w, h / 2),
                        strokeWidth = 1f
                    )

                    // 3. Vertical segments (Fixed grid look)
                    val segments = 12
                    for (i in 0..segments) {
                        val x = (w / segments) * i
                        drawLine(
                            color = Color.White.copy(alpha = 0.15f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1.5f
                        )
                    }
                }

                // Glowing Needle (The Scrubber)
                val density = LocalContext.current.resources.displayMetrics.density
                val needleX = (displayProgress * sliderWidth.toFloat()) / density
                Box(
                    modifier = Modifier
                        .offset(x = needleX.dp - 1.dp)
                        .width(3.dp) // Slightly thicker for visibility
                        .fillMaxHeight()
                        .background(auraPalette.neonAccent)
                        .shadow(elevation = 6.dp, spotColor = auraPalette.neonAccent)
                )
            }
        }

        // PHYSICAL SKEUOMORPHIC CONTROLS DECK
        AuraFrame(
            modifier = Modifier.fillMaxWidth(),
            borderColor = auraPalette.neonAccent.copy(alpha = 0.5f),
            borderWidth = 2.dp,
            padding = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Loop state toggle
                TransportToggle(
                    label = when (uiState.repeatMode) {
                        RepeatMode.OFF -> "REP"
                        RepeatMode.ONE -> "ONE"
                        RepeatMode.ALL -> "ALL"
                    },
                    active = uiState.repeatMode != RepeatMode.OFF,
                    onClick = onRepeatToggle,
                    palette = auraPalette
                )

                // Previous Track
                IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SkipPrevious, null, tint = auraPalette.neonAccent.copy(alpha = 0.8f), modifier = Modifier.size(24.dp))
                }

                // Play / Pause (PSP Style Core Button)
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0F0F13))
                        .clickable { onPlayPauseToggle() }
                        .border(2.dp, if (uiState.isPlaying) auraPalette.secondaryAccent.copy(alpha = 0.8f) else auraPalette.neonAccent.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isPlaying) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp, 24.dp).background(auraPalette.secondaryAccent))
                            Box(modifier = Modifier.size(8.dp, 24.dp).background(auraPalette.secondaryAccent))
                        }
                    } else {
                        Canvas(modifier = Modifier.size(28.dp).offset(x = 2.dp)) {
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, size.height / 2f)
                                lineTo(0f, size.height)
                                close()
                            }
                            drawPath(path, color = auraPalette.neonAccent)
                        }
                    }
                }

                // Next Track
                IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SkipNext, null, tint = auraPalette.neonAccent.copy(alpha = 0.8f), modifier = Modifier.size(24.dp))
                }

                // Shuffle state toggle
                TransportToggle(
                    label = "SHF",
                    active = uiState.isShuffle,
                    onClick = onShuffleToggle,
                    palette = auraPalette
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Accessory HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccessoryToggle(
                    label = "AMP_STAGE",
                    status = if (uiState.isHighGain) "PUSH +12dB" else "NEUTRAL",
                    isActive = uiState.isHighGain,
                    onClick = onHighGainToggle,
                    palette = auraPalette,
                    modifier = Modifier.weight(1f)
                )

                AccessoryToggle(
                    label = "AURA_EQ",
                    status = if (uiState.eqEnabled) uiState.activeEqProfile else "BYPASS",
                    isActive = uiState.eqEnabled,
                    onClick = onEqToggle,
                    palette = auraPalette,
                    modifier = Modifier.weight(1f)
                )

                AccessoryToggle(
                    label = "QUEUE_LEN",
                    status = "SEQ: ${uiState.queueList.size + 1}/${uiState.backlogList.size}",
                    isActive = uiState.queueList.isNotEmpty(),
                    onClick = onQueueClick,
                    palette = auraPalette,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // DYNAMIC LYRICS HUD
        AuraFrame(
            modifier = Modifier.fillMaxWidth(),
            borderColor = auraPalette.neonAccent.copy(alpha = 0.2f),
            borderWidth = 1.dp,
            backgroundColor = Color.Black.copy(alpha = 0.8f),
            padding = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AURA // SYNCED_LYRICS",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "[READY]",
                    color = auraPalette.neonAccent,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            val lyricsList = uiState.lyricsList
            if (lyricsList.isEmpty()) {
                Text(
                    text = "NO_LYRIC_DATA_STREAM_FOUND",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            } else {
                val currentProg = uiState.currentProgSeconds
                val activeLyricIdx = lyricsList.indexOfLast { currentProg >= it.first }.coerceAtLeast(0)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    lyricsList.forEachIndexed { idx, pair ->
                        val isActive = idx == activeLyricIdx
                        val opacity = if (isActive) 1.0f else if (kotlin.math.abs(idx - activeLyricIdx) <= 1) 0.5f else 0.2f

                        Text(
                            text = pair.second.uppercase(),
                            color = if (isActive) auraPalette.secondaryAccent else Color.White.copy(alpha = opacity),
                            fontSize = if (isActive) 14.sp else 10.sp,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
fun TransportToggle(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    palette: AuraPalette
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (active) palette.neonAccent.copy(alpha = 0.25f) else Color.Transparent)
            .border(1.dp, if (active) palette.neonAccent else palette.screenBacklight.copy(alpha = 0.2f), RoundedCornerShape(2.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) palette.neonAccent else palette.screenBacklight.copy(alpha = 0.5f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
