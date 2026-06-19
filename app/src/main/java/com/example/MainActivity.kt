package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import com.example.data.SampleOfflineTracks
import com.example.data.Track
import com.example.ui.components.*
import com.example.util.AuraPalette
import com.example.viewmodel.AuraPlayerViewModel
import com.example.viewmodel.AuraTab
import com.example.viewmodel.DiaryEntry
import com.example.viewmodel.FolderItem
import com.example.viewmodel.PlayerUiState
import kotlin.random.Random
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val viewModel: AuraPlayerViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.scanDeviceTracks()
        }
    }

    private fun requestAudioPermissionAndScan() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        when {
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED -> {
                viewModel.scanDeviceTracks()
            }
            else -> {
                requestPermissionLauncher.launch(permission)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestAudioPermissionAndScan()

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val visualizerBars by viewModel.visualizerBars.collectAsState()
            var showQueueSheet by remember { mutableStateOf(false) }

            val context = LocalContext.current
            LaunchedEffect(uiState.currentTrack.id) {
                val albumId = uiState.currentTrack.albumId
                // Decode bitmap from cache or media contentUri
                val artFile = java.io.File(context.cacheDir, "album_art_${uiState.currentTrack.id}.jpg")
                val bitmap: android.graphics.Bitmap? = try {
                    if (artFile.exists()) {
                        android.graphics.BitmapFactory.decodeFile(artFile.absolutePath)
                    } else if ((albumId != null) && (albumId > 0L)) {
                        val albumArtUri = android.content.ContentUris.withAppendedId(
                            "content://media/external/audio/albumart".toUri(),
                            albumId,
                        )
                        context.contentResolver.openInputStream(albumArtUri).use { inputStream ->
                            android.graphics.BitmapFactory.decodeStream(inputStream)
                        }
                    } else {
                        null
                    }
                } catch (_: Exception) {
                    null
                }
                viewModel.extractColorsFromArt(bitmap, uiState.currentTrack.id)
            }

            val currentPalette by remember(uiState.activePalette) {
                derivedStateOf { uiState.activePalette }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.theme.LocalAuraColors provides currentPalette
            ) {
                AuraCrtContainer(palette = currentPalette) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    containerColor = Color.Transparent
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // System Branded Facia Header block
                        AuraFaciaHeader(palette = uiState.activePalette)

                        Spacer(modifier = Modifier.height(8.dp))

                        // Dynamic Tab Router Display Frame
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (uiState.currentTab) {
                                AuraTab.FOLDERS -> {
                                    FolderBrowsingScreen(
                                        uiState = uiState,
                                        onFolderSelected = { viewModel.selectFolder(it) },
                                        onClearSelectedFolder = { viewModel.clearSelectedFolder() },
                                        onPlayTrack = { viewModel.playTrack(it) },
                                        onAddTrackToPlaylist = { plId, trId, onRes ->
                                            viewModel.addTrackToPlaylist(plId, trId, onRes)
                                        },
                                        onAddTracksToPlaylist = { plId, trIds, onRes ->
                                            viewModel.addTracksToPlaylist(plId, trIds, onRes)
                                        },
                                        onAddToQueue = { viewModel.addToQueue(it) },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onLoadSongsByArtist = { folder, artist ->
                                            viewModel.loadSongsByArtistInFolder(folder, artist)
                                        },
                                        onLoadSongsByAlbum = { folder, album ->
                                            viewModel.loadSongsByAlbumInFolder(folder, album)
                                        },
                                        palette = uiState.activePalette
                                    )
                                }
                                AuraTab.DISCOGRAPHY -> {
                                    DiscographyScreen(
                                        uiState = uiState,
                                        onTrackSelected = { viewModel.selectTrack(it) },
                                        onScanClick = { requestAudioPermissionAndScan() },
                                        onAddTrackToPlaylist = { plId, trId, onRes ->
                                            viewModel.addTrackToPlaylist(plId, trId, onRes)
                                        },
                                        onAddTracksToPlaylist = { plId, trIds, onRes ->
                                            viewModel.addTracksToPlaylist(plId, trIds, onRes)
                                        },
                                        onAddToQueue = { viewModel.addToQueue(it) },
                                        onPlayNext = { viewModel.playNext(it) },
                                        palette = uiState.activePalette
                                    )
                                }
                                AuraTab.NOW_PLAYING -> AuraNowPlayingTab(
                                     uiState = uiState,
                                     visualizerBars = visualizerBars,
                                     onPlayPauseToggle = { viewModel.togglePlayPause() },
                                     onNext = { viewModel.skipNext() },
                                     onPrev = { viewModel.skipPrevious() },
                                     onSeek = { viewModel.seekTo(it) },
                                     onHighGainToggle = { viewModel.toggleHighGain() },
                                     onEqToggle = { viewModel.toggleEq() },
                                     onShuffleToggle = { viewModel.toggleShuffle() },
                                     onRepeatToggle = { viewModel.toggleRepeat() },
                                     palette = uiState.activePalette,
                                     onQueueClick = { showQueueSheet = true }
                                )
                                AuraTab.EQ -> AuraEqTab(
                                    uiState = uiState,
                                    onPresetSelected = { viewModel.selectEqPreset(it) },
                                    onSliderChanged = { idx, dbVal -> viewModel.updateEqSlider(idx, dbVal) },
                                    onAutoEqQueryChanged = { viewModel.updateAutoEqQuery(it) },
                                    onApplyAutoEq = { viewModel.applyHeadphoneProfile(it) },
                                    onSaveCustomPreset = { name, sliders -> viewModel.saveCustomPreset(name, sliders) },
                                    onDeleteCustomPreset = { id -> viewModel.deleteCustomPreset(id) },
                                    onLoadCustomPreset = { preset -> viewModel.loadCustomPreset(preset) },
                                    palette = uiState.activePalette
                                )
                                AuraTab.PLAYLISTS -> {
                                    PlaylistScreen(
                                        uiState = uiState,
                                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                                        onPlaylistSelected = { viewModel.selectPlaylist(it) },
                                        onGenreSelected = { viewModel.selectGenre(it) },
                                        onBackToPlaylists = { viewModel.clearSelectedPlaylist() },
                                        onPlayTrack = { viewModel.playTrack(it) },
                                        onRemoveTrackFromPlaylist = { plId, trId ->
                                            viewModel.removeTrackFromPlaylist(plId, trId)
                                        },
                                        palette = uiState.activePalette
                                    )
                                }
                            }
                        }

                        if (uiState.currentTab != AuraTab.NOW_PLAYING) {
                            MiniPlayer(
                                uiState = uiState,
                                onPlayPauseToggle = { viewModel.togglePlayPause() },
                                onPrevClick = { viewModel.skipPrevious() },
                                onNextClick = { viewModel.skipNext() },
                                onClick = { viewModel.selectTab(AuraTab.NOW_PLAYING) },
                                palette = uiState.activePalette
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        AuraModuleTabsRow(
                            selectedTab = uiState.currentTab,
                            onTabSelected = { viewModel.selectTab(it) },
                            palette = uiState.activePalette
                        )

                        if (showQueueSheet) {
                            QueueScreen(
                                onDismiss = { showQueueSheet = false },
                                viewModel = viewModel,
                                palette = uiState.activePalette
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun AuraFaciaHeader(palette: AuraPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiniScrewHole(color = palette.neonAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "AURA",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            Text(
                text = " // SYSTEM RACK D-458",
                color = palette.neonAccent,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(palette.secondaryAccent.copy(alpha = 0.15f))
                    .border(1.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "DAC: SHARP",
                    color = palette.secondaryAccent,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            MiniScrewHole(color = palette.neonAccent)
        }
    }
}

@Composable
fun AuraModuleTabsRow(
    selectedTab: AuraTab,
    onTabSelected: (AuraTab) -> Unit,
    palette: AuraPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF070709))
            .border(1.dp, palette.neonAccent.copy(alpha = 0.15f))
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuraTab.entries.forEach { tab ->
            val isSelected = selectedTab == tab
            val icon = when (tab) {
                AuraTab.FOLDERS -> Icons.Default.Folder
                AuraTab.DISCOGRAPHY -> Icons.Default.Album
                AuraTab.NOW_PLAYING -> Icons.Default.PlayArrow
                AuraTab.EQ -> Icons.Default.Tune
                AuraTab.PLAYLISTS -> Icons.AutoMirrored.Filled.List
            }
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onTabSelected(tab) }
                    .testTag("tab_button_${tab.name}")
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.name,
                    tint = if (isSelected) palette.neonAccent else Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp)
                )
                
                // Micro LED Indicator (Y2K Walkman Hardware style!)
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (isSelected) palette.neonAccent else Color.Transparent
                        )
                )
            }
        }
    }
}

// ==================== TAB MODULES ====================

@Composable
fun AuraNowPlayingTab(
    uiState: PlayerUiState,
    visualizerBars: List<Float>,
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
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
            palette = palette
        )

        val progressNorm = if (uiState.currentTrack.durationSeconds > 0) {
            uiState.currentProgSeconds.toFloat() / uiState.currentTrack.durationSeconds
        } else 0f

        // Spin disk art panel
        AlbumArtDeck(
            track = uiState.currentTrack,
            isPlaying = uiState.isPlaying,
            progress = progressNorm,
            palette = palette,
            modifier = Modifier.height(144.dp)
        )

        // SEEK PROGRESS CONTROL BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                .padding(10.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(java.util.Locale.US, "%02d:%02d", uiState.currentProgSeconds / 60, uiState.currentProgSeconds % 60),
                    color = palette.neonAccent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "HARDWARE BITSTREAM PROGRESS",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = uiState.currentTrack.durationFormatted,
                    color = palette.neonAccent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            var sliderWidth by remember { mutableIntStateOf(0) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(Color.Black, RoundedCornerShape(2.dp))
                    .onGloballyPositioned { coordinates ->
                        sliderWidth = coordinates.size.width
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (sliderWidth > 0 && uiState.currentTrack.durationSeconds > 0) {
                                val fraction = (offset.x / sliderWidth).coerceIn(0f, 1f)
                                val targetSeconds = (fraction * uiState.currentTrack.durationSeconds).toInt()
                                onSeek(targetSeconds)
                            }
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                // Glow progress fill
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressNorm.coerceIn(0.01f, 1f))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(palette.secondaryAccent, palette.neonAccent)
                            )
                        )
                )

                // Classic neon tick marks on seek timeline
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ticks = 10
                    for (i in 1 until ticks) {
                        val tx = (size.width / ticks) * i
                        drawLine(
                            color = Color.White.copy(alpha = 0.25f),
                            start = Offset(tx, 0f),
                            end = Offset(tx, size.height),
                            strokeWidth = 1f
                        )
                    }
                }
            }
        }

        // PHYSICAL SKEUOMORPHIC CONTROLS DECK
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(2.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Loop state toggle
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.isRepeat) palette.secondaryAccent.copy(alpha = 0.2f) else Color.Transparent)
                        .border(1.dp, if (uiState.isRepeat) palette.secondaryAccent else Color.DarkGray, RoundedCornerShape(4.dp))
                        .clickable { onRepeatToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "REP",
                        color = if (uiState.isRepeat) palette.secondaryAccent else Color.Gray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Custom vector Previous Track Button (Zero resolve errors!)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1B1B22))
                        .border(1.2.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .clickable { onPrev() }
                        .testTag("prev_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val w = size.width
                        val h = size.height
                        // Draw vertical bar on left
                        drawRect(color = Color.White, topLeft = Offset(0f, 0f), size = Size(3f, h))
                        // Draw two overlapping left-facing triangles
                        val path = Path().apply {
                            moveTo(w, 0f)
                            lineTo(w * 0.45f, h / 2f)
                            lineTo(w, h)
                            close()
                            moveTo(w * 0.45f, 0f)
                            lineTo(3f, h / 2f)
                            lineTo(w * 0.45f, h)
                            close()
                        }
                        drawPath(path, color = Color.White)
                    }
                }

                // Custom Play / Pause Button with responsive Canvas drawings
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(if (uiState.isPlaying) Color(0xFFD32F2F) else palette.neonAccent)
                        .clickable { onPlayPauseToggle() }
                        .border(2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(27.dp))
                        .testTag("play_pause_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isPlaying) {
                        // Custom Drawn Pause Bars
                        Canvas(modifier = Modifier.size(16.dp)) {
                            val w = size.width
                            val h = size.height
                            drawRect(color = Color.White, topLeft = Offset(w * 0.22f, 0f), size = Size(4.5f, h))
                            drawRect(color = Color.White, topLeft = Offset(w * 0.62f, 0f), size = Size(4.5f, h))
                        }
                    } else {
                        // Custom Drawn Play Triangle
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val w = size.width
                            val h = size.height
                            val path = Path().apply {
                                moveTo(w * 0.2f, 0f)
                                lineTo(w, h / 2f)
                                lineTo(w * 0.2f, h)
                                close()
                            }
                            drawPath(path, color = Color.Black)
                        }
                    }
                }

                // Custom vector Next Track Button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1B1B22))
                        .border(1.2.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .clickable { onNext() }
                        .testTag("next_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val w = size.width
                        val h = size.height
                        // Draw vertical bar on right
                        drawRect(color = Color.White, topLeft = Offset(w - 3f, 0f), size = Size(3f, h))
                        // Draw two overlapping right-facing triangles
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w * 0.55f, h / 2f)
                            lineTo(0f, h)
                            close()
                            moveTo(w * 0.55f, 0f)
                            lineTo(w - 3f, h / 2f)
                            lineTo(w * 0.55f, h)
                            close()
                        }
                        drawPath(path, color = Color.White)
                    }
                }

                // Shuffle state toggle
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.isShuffle) palette.neonAccent.copy(alpha = 0.15f) else Color.Transparent)
                        .border(1.dp, if (uiState.isShuffle) palette.neonAccent else Color.DarkGray, RoundedCornerShape(4.dp))
                        .clickable { onShuffleToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SHF",
                        color = if (uiState.isShuffle) palette.neonAccent else Color.Gray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Amp Accessory states button triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccessoryToggle(
                    label = "AMP INPUT STAGE",
                    status = if (uiState.isHighGain) "+12dB PUSH active" else "Neutral Line Out",
                    isActive = uiState.isHighGain,
                    onClick = onHighGainToggle,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    tag = "high_gain_toggle"
                )

                AccessoryToggle(
                    label = "AURA CORE EQUALIZER",
                    status = if (uiState.eqEnabled) "DuraLink Custom" else "Pure Bypass",
                    isActive = uiState.eqEnabled,
                    onClick = onEqToggle,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    tag = "eq_bypass_toggle"
                )

                AccessoryToggle(
                    label = "PLAYBACK QUEUE MATRIX",
                    status = "Queue: ${uiState.queueList.size}",
                    isActive = uiState.queueList.isNotEmpty(),
                    onClick = onQueueClick,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    tag = "queue_toggle"
                )
            }
        }

        // SYNCHRONIZED KARAOKE LYRICS DISPLAY MODULE
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black)
                .border(1.5.dp, palette.neonAccent.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AURA SYNCED LYRICS",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "[TAG SOURCE: LVR_METADATA]",
                    color = palette.neonAccent,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Discover and display current lyrics corresponding to time
            val lyricsList = uiState.lyricsList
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
                        text = pair.second,
                        color = if (isActive) palette.secondaryAccent else Color.White.copy(alpha = opacity),
                        fontSize = if (isActive) 13.sp else 11.sp,
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AuraLibraryTab(
    uiState: PlayerUiState,
    onTrackSelected: (Track) -> Unit,
    onScanClick: () -> Unit,
    onAddTrackToPlaylist: (Long, Long, (String) -> Unit) -> Unit,
    onAddTracksToPlaylist: (Long, List<Long>, (String, Int) -> Unit) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    palette: AuraPalette
) {
    var songForPlaylistDialog by remember { mutableStateOf<Track?>(null) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Mode Header Selector
        Text(
            text = "ALL STORAGE SONGS / METADATA MATRIX",
            color = palette.secondaryAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        // Standard metadata tracks database list screen
        PlaylistDeck(
            currentTrack = uiState.currentTrack,
            isPlaying = uiState.isPlaying,
            tracksList = uiState.tracksList,
            playlistsList = uiState.playlistsList,
            onTrackSelected = onTrackSelected,
            onScanClick = { onScanClick() },
            onAddClick = { songForPlaylistDialog = it },
            onAddTracksToPlaylist = onAddTracksToPlaylist,
            onAddToQueue = onAddToQueue,
            onPlayNext = onPlayNext,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
    }

    songForPlaylistDialog?.let { targetSong ->
        XPDialog(
            title = "ADD TO PLAYLIST MATCH",
            onDismissRequest = { songForPlaylistDialog = null },
            dismissButton = {
                XPButton(text = "ABORT", onClick = { songForPlaylistDialog = null })
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Map '${targetSong.title}' to SQL sectors:",
                    color = Color.Black.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                if (uiState.playlistsList.isEmpty()) {
                    Text(
                        text = "[ERROR] No available playlists found. Initialize one in the PLAYLISTS tab first.",
                        color = Color.Red.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(uiState.playlistsList) { playlist ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFF003C74)) // Dark blue border
                                    .clickable {
                                        onAddTrackToPlaylist(playlist.id, targetSong.id.toLong()) { playlistName ->
                                            Toast.makeText(context, "Added to $playlistName", Toast.LENGTH_SHORT).show()
                                        }
                                        songForPlaylistDialog = null
                                    }
                                    .padding(8.dp)
                                    .testTag("dialog_select_playlist_${playlist.name}")
                            ) {
                                Text(
                                    text = playlist.name.uppercase(),
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuraEqTab(
    uiState: PlayerUiState,
    onPresetSelected: (String) -> Unit,
    onSliderChanged: (Int, Float) -> Unit,
    onAutoEqQueryChanged: (String) -> Unit,
    onApplyAutoEq: (String) -> Unit,
    onSaveCustomPreset: (String, List<Float>) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onLoadCustomPreset: (com.example.data.CustomEqPreset) -> Unit,
    palette: AuraPalette
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Multi-band rack equalizer component
        EqualizerDeck(
            eqEnabled = uiState.eqEnabled,
            selectedPreset = uiState.selectedEqPreset,
            eqSliders = uiState.eqSliders,
            onPresetSelected = onPresetSelected,
            onSliderChanged = onSliderChanged,
            customPresetsList = uiState.customPresetsList,
            onSaveCustomPreset = onSaveCustomPreset,
            onDeleteCustomPreset = onDeleteCustomPreset,
            onLoadCustomPreset = onLoadCustomPreset,
            palette = palette
        )

        // AUTO-EQ PROFILE DIRECT TARGET SEARCH COUPLER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.5.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "AUTOEQ TARGET PROFILE INTEGRATION",
                color = palette.secondaryAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Match direct compensation curves for standard reference IEM models",
                color = Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Search query bar field
            OutlinedTextField(
                value = uiState.autoEqProfileQuery,
                onValueChange = onAutoEqQueryChanged,
                modifier = Modifier.fillMaxWidth().testTag("auto_eq_input"),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                placeholder = { Text("Search e.g. Sennheiser, Moondrop...", color = Color.DarkGray, fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonAccent,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedContainerColor = Color.Black,
                    unfocusedContainerColor = Color.Black
                ),
                maxLines = 1,
                trailingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "search", tint = palette.neonAccent) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Filter targets list matching search query
            val rawProfiles = listOf(
                "Sennheiser HD600 Reference Slate",
                "Moondrop Aria IEM Target",
                "Sony IER-M9 Stage Flat",
                "KZ ZSN Pro Bright Acoustic",
                "Generic Harman In-Ear Curve 2021"
            )
            val filteredProfiles = rawProfiles.filter {
                it.contains(uiState.autoEqProfileQuery, ignoreCase = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                filteredProfiles.forEach { profile ->
                    val isCurrent = uiState.selectedHeadphoneProfile == profile

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isCurrent) palette.neonAccent else Color.Black)
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.2f))
                            .clickable {
                                onApplyAutoEq(profile)
                                Toast.makeText(context, "$profile loaded into Hardware Phase Modulators", Toast.LENGTH_SHORT).show()
                            }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile,
                            color = if (isCurrent) Color.Black else Color.White,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        if (isCurrent) {
                            Text(
                                text = "ACTIVE COMP",
                                color = Color.Black,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniScrewHole(color: Color) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF2E2E38)) // screw cavity color
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Screw line flathead slot
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.4f))
        )
    }
}

@Composable
fun AccessoryToggle(
    label: String,
    status: String,
    isActive: Boolean,
    onClick: () -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier,
    tag: String
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black)
            .border(
                1.dp,
                if (isActive) palette.neonAccent.copy(alpha = 0.4f) else Color.DarkGray,
                RoundedCornerShape(4.dp)
            )
            .clickable { onClick() }
            .padding(8.dp)
            .testTag(tag)
    ) {
        Column {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.61f),
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status,
                    color = if (isActive) palette.neonAccent else Color.DarkGray,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                // tiny indicator light
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(if (isActive) palette.neonAccent else Color.Red)
                )
            }
        }
    }
}
