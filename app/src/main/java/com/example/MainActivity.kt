package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.ViewModelProvider
import com.example.viewmodel.AuraPlayerViewModel
import com.example.viewmodel.AuraViewModelFactory
import com.example.viewmodel.AuraTab
import com.example.ui.components.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: AuraPlayerViewModel

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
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

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            viewModel.scanDeviceTracks()
        } else {
            requestPermissionLauncher.launch(permission)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val factory = AuraViewModelFactory(application)
        viewModel = ViewModelProvider(this, factory)[AuraPlayerViewModel::class.java]

        requestAudioPermissionAndScan()

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            com.example.ui.theme.MyApplicationTheme(palette = uiState.activePalette) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    AuraCrtContainer(
                        palette = uiState.activePalette,
                        isPlaying = uiState.isPlaying,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    AnimatedContent(
                                        targetState = uiState.currentTab,
                                        transitionSpec = {
                                            fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                                        },
                                        label = "tab_transition"
                                    ) { targetTab ->
                                        when (targetTab) {
                                            AuraTab.FOLDERS -> {
                                                FolderBrowsingScreen(
                                                    uiState = uiState,
                                                    onFolderSelected = { viewModel.selectFolder(it) },
                                                    onClearSelectedFolder = { viewModel.clearSelectedFolder() },
                                                    onPlayTrack = { viewModel.playTrack(it) },
                                                    onAddTrackToPlaylist = { plId, trId, onRes -> viewModel.addTrackToPlaylist(plId, trId, onRes) },
                                                    onAddTracksToPlaylist = { plId, trIds, onRes -> viewModel.addTracksToPlaylist(plId, trIds, onRes) },
                                                    onAddToQueue = { viewModel.addToQueue(it) },
                                                    onAddAllToQueue = { viewModel.addAllToQueue(it) },
                                                    onPlayNext = { viewModel.playNext(it) },
                                                    onLoadSongsByArtist = { f, a -> viewModel.loadSongsByArtistInFolder(f, a) },
                                                    onLoadSongsByAlbum = { f, alb -> viewModel.loadSongsByAlbumInFolder(f, alb) },
                                                    onCreatePlaylistFromFolder = { n, t, a, onRes -> viewModel.createPlaylistFromFolder(n, t, a, onRes) },
                                                    palette = uiState.activePalette
                                                )
                                            }
                                            AuraTab.DISCOGRAPHY -> {
                                                DiscographyScreen(
                                                    uiState = uiState,
                                                    onTrackSelected = { viewModel.playTrackFromAllSongs(it) },
                                                    onScanClick = { viewModel.scanDeviceTracks() },
                                                    onAddTrackToPlaylist = { plId, trId, onRes -> viewModel.addTrackToPlaylist(plId, trId, onRes) },
                                                    onAddTracksToPlaylist = { plId, trIds, onRes -> viewModel.addTracksToPlaylist(plId, trIds, onRes) },
                                                    onAddToQueue = { viewModel.addToQueue(it) },
                                                    onAddAllToQueue = { viewModel.addAllToQueue(it) },
                                                    onPlayNext = { viewModel.playNext(it) },
                                                    palette = uiState.activePalette
                                                )
                                            }
                                            AuraTab.NOW_PLAYING -> {
                                                AuraNowPlayingTab(
                                                    uiState = uiState,
                                                    visualizerBars = viewModel.visualizerBars,
                                                    onPlayPauseToggle = { viewModel.togglePlayPause() },
                                                    onNext = { viewModel.skipNext() },
                                                    onPrev = { viewModel.skipPrevious() },
                                                    onSeek = { viewModel.seekTo(it) },
                                                    onHighGainToggle = { viewModel.toggleHighGain() },
                                                    onEqToggle = { viewModel.toggleEq() },
                                                    onShuffleToggle = { viewModel.toggleShuffle() },
                                                    onRepeatToggle = { viewModel.toggleRepeat() },
                                                    palette = uiState.activePalette,
                                                    onQueueClick = { viewModel.toggleQueueHud() }
                                                )
                                            }
                                            AuraTab.EQ -> {
                                                EqualizerDeck(
                                                    eqEnabled = uiState.eqEnabled,
                                                    selectedPreset = uiState.activeEqProfile,
                                                    eqSliders = uiState.eqSliders,
                                                    onPresetSelected = { viewModel.selectEqPreset(it) },
                                                    onSliderChanged = { idx, v -> viewModel.updateEqSlider(idx, v) },
                                                    customPresetsList = uiState.customPresetsList,
                                                    onSaveCustomPreset = { name, sliders -> viewModel.saveCustomPreset(name, sliders) },
                                                    onDeleteCustomPreset = { id -> viewModel.deleteCustomPreset(id) },
                                                    onLoadCustomPreset = { preset -> viewModel.loadCustomPreset(preset) },
                                                    palette = uiState.activePalette
                                                )
                                            }
                                            AuraTab.PLAYLISTS -> {
                                                PlaylistScreen(
                                                    uiState = uiState,
                                                    onCreatePlaylist = { viewModel.createPlaylist(it) },
                                                    onPlaylistSelected = { viewModel.selectPlaylist(it) },
                                                    onGenreSelected = { viewModel.selectGenre(it) },
                                                    onBackToPlaylists = { viewModel.clearSelectedPlaylist() },
                                                    onPlayTrack = { viewModel.playTrack(it) },
                                                    onRemoveTrackFromPlaylist = { plId, trId -> viewModel.removeTrackFromPlaylist(plId, trId) },
                                                    onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                                    onUpdatePlaylistOrder = { plId, orderedIds -> viewModel.updatePlaylistOrder(plId, orderedIds) },
                                                    onRenamePlaylist = { plId, newName -> viewModel.renamePlaylist(plId, newName) },
                                                    onDuplicatePlaylist = { plId -> viewModel.duplicatePlaylist(plId) },
                                                    onClearPlaylist = { plId -> viewModel.clearPlaylist(plId) },
                                                    onRemoveTracksFromPlaylist = { plId, trIds -> viewModel.removeTracksFromPlaylist(plId, trIds) },
                                                    onToggleSelection = { trId -> viewModel.togglePlaylistSongSelection(trId) },
                                                    onSelectAll = { viewModel.selectAllPlaylistSongs() },
                                                    onClearSelection = { viewModel.clearPlaylistSelection() },
                                                    onAddToQueue = { viewModel.addToQueue(it) },
                                                    onAddAllToQueue = { viewModel.addAllToQueue(it) },
                                                    onPlayNext = { viewModel.playNext(it) },
                                                    palette = uiState.activePalette
                                                )
                                            }
                                        }
                                    }
                                }

                                if (uiState.currentTab != AuraTab.NOW_PLAYING) {
                                    MiniPlayer(
                                        uiState = uiState,
                                        onPlayPauseToggle = { viewModel.togglePlayPause() },
                                        onPrevClick = { viewModel.skipPrevious() },
                                        onNextClick = { viewModel.skipNext() },
                                        palette = uiState.activePalette,
                                        onClick = { viewModel.selectTab(AuraTab.NOW_PLAYING) }
                                    )
                                }

                                NavigationBar(
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                                    containerColor = Color(0xFF0F0F13),
                                    tonalElevation = 8.dp
                                ) {
                                    val tabs = listOf(
                                        Triple(AuraTab.FOLDERS, Icons.Default.Folder, "FILES"),
                                        Triple(AuraTab.DISCOGRAPHY, Icons.Default.Album, "MUSIC"),
                                        Triple(AuraTab.NOW_PLAYING, Icons.Default.PlayArrow, "PLAY"),
                                        Triple(AuraTab.PLAYLISTS, Icons.Default.List, "LISTS"),
                                        Triple(AuraTab.EQ, Icons.Default.GraphicEq, "EQ")
                                    )
                                    tabs.forEach { (tab, icon, label) ->
                                        NavigationBarItem(
                                            selected = uiState.currentTab == tab,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = {
                                                Text(
                                                    text = label,
                                                    fontSize = 9.sp,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = uiState.activePalette.neonAccent,
                                                selectedTextColor = uiState.activePalette.neonAccent,
                                                unselectedIconColor = Color.Gray,
                                                unselectedTextColor = Color.Gray,
                                                indicatorColor = Color.Transparent
                                            )
                                        )
                                    }
                                }
                            }

                            if (uiState.isQueueVisible) {
                                QueueScreen(
                                    onDismiss = { viewModel.toggleQueueHud() },
                                    uiState = uiState,
                                    onRemoveFromQueue = { viewModel.removeFromQueue(it) },
                                    onReorderQueue = { from, to -> viewModel.reorderQueue(from, to) },
                                    onClearQueue = { viewModel.clearQueue() },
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

