package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SampleOfflineTracks
import com.example.data.Track
import com.example.util.AuraPalette

import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import com.example.ui.components.AlphabetScroller

@Composable
fun PlaylistDeck(
    currentTrack: Track,
    isPlaying: Boolean,
    tracksList: List<Track> = SampleOfflineTracks,
    playlistsList: List<com.example.data.PlaylistEntity> = emptyList(),
    onTrackSelected: (Track) -> Unit,
    onScanClick: (() -> Unit)? = null,
    onAddClick: ((Track) -> Unit)? = null,
    onAddTracksToPlaylist: ((Long, List<Long>, (String, Int) -> Unit) -> Unit)? = null,
    onAddToQueue: ((Track) -> Unit)? = null,
    onPlayNext: ((Track) -> Unit)? = null,
    palette: AuraPalette,
    modifier: Modifier = Modifier,
    showAlphabetScroller: Boolean = false,
) {
    val context = LocalContext.current
    var singlePlaylistDialogTrack by remember { mutableStateOf<Track?>(null) }
    var batchPlaylistDialog by remember { mutableStateOf(false) }

    var multiSelectMode by remember { mutableStateOf(false) }
    val selectedSongs = remember { mutableStateListOf<Long>() }

    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val availableLetters = remember(tracksList) {
        tracksList.mapNotNull { it.title.firstOrNull()?.uppercaseChar() }.toSet()
    }

    val letterIndexMap = remember(tracksList) {
        val map = mutableMapOf<Char, Int>()
        tracksList.forEachIndexed { index, track ->
            val firstChar = track.title.firstOrNull()?.uppercaseChar() ?: '#'
            if (!map.containsKey(firstChar)) {
                map[firstChar] = index
            }
        }
        map
    }

    // Reset multi selection when tracks change
    LaunchedEffect(tracksList) {
        multiSelectMode = false
        selectedSongs.clear()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0F0F13))
            .border(2.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(10.dp)
            .testTag("playlist_deck")
    ) {
        // Deck Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = "Playlist",
                    tint = palette.neonAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "AURA DECK PLAYLIST // OFFLINE_FLAC",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "FILES: ${tracksList.size} // LOSSLESS",
                color = palette.neonAccent.copy(alpha = 0.8f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Multi-select control bar
        if (multiSelectMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SELECTED: ${selectedSongs.size}",
                    color = palette.neonAccent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            tracksList.forEach { if (!selectedSongs.contains(it.id.toLong())) selectedSongs.add(it.id.toLong()) }
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("ALL", color = Color.White, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    }
                    TextButton(
                        onClick = { selectedSongs.clear() },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("CLEAR", color = Color.White, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    }
                    Button(
                        onClick = {
                            if (selectedSongs.isNotEmpty()) {
                                batchPlaylistDialog = true
                            } else {
                                Toast.makeText(context, "Select songs first", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.neonAccent),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(2.dp)
                    ) {
                        Text("ADD TO...", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    IconButton(
                        onClick = {
                            multiSelectMode = false
                            selectedSongs.clear()
                        },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Red, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Tracks Scroll List
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(Color.Black, RoundedCornerShape(4.dp))
                .border(1.dp, palette.neonAccent.copy(alpha = 0.15f))
                .padding(4.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(tracksList) { index, track ->
                        val isSelected = track.id == currentTrack.id
                        val isChecked = selectedSongs.contains(track.id.toLong())

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (isSelected) palette.neonAccent else Color.Transparent
                            )
                            .clickable {
                                if (multiSelectMode) {
                                    if (isChecked) {
                                        selectedSongs.remove(track.id.toLong())
                                    } else {
                                        selectedSongs.add(track.id.toLong())
                                    }
                                } else {
                                    onTrackSelected(track)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("track_item_${track.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Track title label
                        Row(
                            modifier = Modifier.weight(0.64f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (multiSelectMode) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .border(0.8.dp, if (isSelected) Color.Black else palette.neonAccent, RoundedCornerShape(1.dp))
                                        .background(if (isChecked) (if (isSelected) Color.Black else palette.neonAccent) else Color.Transparent)
                                        .clickable {
                                            if (isChecked) {
                                                selectedSongs.remove(track.id.toLong())
                                            } else {
                                                selectedSongs.add(track.id.toLong())
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Text("✔", color = if (isSelected) palette.neonAccent else Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Text(
                                text = String.format(java.util.Locale.US, "%02d. ", index + 1),
                                color = if (isSelected) Color.Black else palette.neonAccent.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            
                            Column {
                                Text(
                                    text = track.title,
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist} // ${track.sampleRate}",
                                    color = if (isSelected) Color.Black.copy(alpha = 0.8f) else Color.Gray,
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Duration block, speaker icon, and options menu
                        Row(
                            modifier = Modifier.weight(0.36f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSelected && isPlaying) {
                                Text(
                                    text = "🔊 ",
                                    color = Color.Black,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Text(
                                text = track.durationFormatted,
                                color = if (isSelected) Color.Black else palette.neonAccent.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium
                            )

                            Spacer(modifier = Modifier.width(6.dp))
                            
                            // Context Dropdown Action Menu
                            var showRowMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(
                                    onClick = { showRowMenu = true },
                                    modifier = Modifier.size(20.dp).testTag("deck_song_menu_${track.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Options",
                                        tint = if (isSelected) Color.Black else palette.neonAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showRowMenu,
                                    onDismissRequest = { showRowMenu = false },
                                    modifier = Modifier.background(Color(0xFF131317)).border(1.dp, palette.neonAccent.copy(alpha = 0.4f))
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("ADD TO PLAYLIST", color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                                        onClick = {
                                            showRowMenu = false
                                            if (onAddClick != null) {
                                                onAddClick(track)
                                            } else {
                                                singlePlaylistDialogTrack = track
                                            }
                                        }
                                    )
                                    if (onAddToQueue != null) {
                                        DropdownMenuItem(
                                            text = { Text("ADD TO QUEUE", color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                                            onClick = {
                                                showRowMenu = false
                                                onAddToQueue(track)
                                                Toast.makeText(context, "Added '${track.title}' to play queue", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                    if (onPlayNext != null) {
                                        DropdownMenuItem(
                                            text = { Text("PLAY NEXT", color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                                            onClick = {
                                                showRowMenu = false
                                                onPlayNext(track)
                                                Toast.makeText(context, "'${track.title}' will play next", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("MULTI-SELECT", color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                                        onClick = {
                                            showRowMenu = false
                                            multiSelectMode = true
                                            selectedSongs.clear()
                                            selectedSongs.add(track.id.toLong())
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (index < tracksList.size - 1) {
                        HorizontalDivider(
                            color = palette.neonAccent.copy(alpha = 0.08f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
            if (showAlphabetScroller && availableLetters.isNotEmpty()) {
                AlphabetScroller(
                    availableLetters = availableLetters,
                    onLetterSelected = { letter ->
                        val targetIndex = letterIndexMap[letter] ?: letterIndexMap.entries.find { it.key >= letter }?.value
                        if (targetIndex != null) {
                            coroutineScope.launch {
                                lazyListState.scrollToItem(targetIndex)
                            }
                        }
                    },
                    palette = palette,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp)
                        .width(18.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

        // Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PlaylistActBtn(
                text = "SCAN STORAGE",
                onClick = {
                    if (onScanClick != null) {
                        onScanClick()
                    } else {
                        Toast.makeText(context, "Scanning local SD card storage for custom FLAC streams...", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier.weight(1.2f),
                palette = palette
            )
            PlaylistActBtn(
                text = "CLEAR ALL",
                onClick = {
                    Toast.makeText(context, "AURA list protected. Pre-loaded high-fidelity studio tracks cannot be cleared.", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                palette = palette
            )
            PlaylistActBtn(
                text = "RE-INDEX",
                onClick = {
                    if (onScanClick != null) {
                        onScanClick()
                    } else {
                        Toast.makeText(context, "Scanning folder: /storage/emulated/0/Music/FLAC... found 6 dynamic lossless tracks.", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier.weight(1.2f),
                palette = palette
            )
        }
    }

    // Single Add Playlist Selection Dialog
    singlePlaylistDialogTrack?.let { targetSong ->
        XPDialog(
            title = "ADD TO PLAYLIST MATCH",
            onDismissRequest = { singlePlaylistDialogTrack = null },
            dismissButton = {
                XPButton(text = "ABORT", onClick = { singlePlaylistDialogTrack = null })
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

                if (playlistsList.isEmpty()) {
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
                        itemsIndexed(playlistsList) { _, playlist ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFF003C74))
                                    .clickable {
                                        onAddTracksToPlaylist?.invoke(playlist.id, listOf(targetSong.id.toLong())) { playlistName, count ->
                                            val message = if (count > 0) "Added to $playlistName" else "Already in playlist"
                                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                        }
                                        singlePlaylistDialogTrack = null
                                    }
                                    .padding(8.dp)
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

    // MULTIPLE SONGS BATCH PLAYLIST DIALOG
    if (batchPlaylistDialog && onAddTracksToPlaylist != null) {
        val selectedIdsList = selectedSongs.toList()
        XPDialog(
            title = "BATCH ADD TO PLAYLIST",
            onDismissRequest = { batchPlaylistDialog = false },
            dismissButton = {
                XPButton(text = "ABORT", onClick = { batchPlaylistDialog = false })
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Map ${selectedIdsList.size} selected songs to SQL sectors:",
                    color = Color.Black.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                if (playlistsList.isEmpty()) {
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
                        itemsIndexed(playlistsList) { _, playlist ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFF003C74))
                                    .clickable {
                                        onAddTracksToPlaylist(playlist.id, selectedIdsList) { playlistName, count ->
                                            Toast.makeText(context, "Added $count songs to $playlistName", Toast.LENGTH_SHORT).show()
                                        }
                                        batchPlaylistDialog = false
                                        multiSelectMode = false
                                        selectedSongs.clear()
                                    }
                                    .padding(8.dp)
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
fun PlaylistActBtn(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    palette: AuraPalette
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(32.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF131317),
            contentColor = palette.neonAccent
        ),
        border = BorderStroke(1.dp, palette.neonAccent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(2.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = palette.neonAccent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
