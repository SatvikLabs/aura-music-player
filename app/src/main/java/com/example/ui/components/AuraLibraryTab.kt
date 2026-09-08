package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Track
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState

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
