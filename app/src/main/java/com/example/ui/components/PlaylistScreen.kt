package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

// Helper to get genre emojis
fun getGenreIcon(genre: String): String {
    return when (genre.lowercase(java.util.Locale.US)) {
        "rock" -> "🎸"
        "jazz", "acid jazz" -> "🎷"
        "classical" -> "🎻"
        "electronic", "techno", "edm", "device audio" -> "🎛️"
        "hip-hop", "hip hop", "rap", "classic rap" -> "🎤"
        "metal", "heavy metal" -> "🤘"
        "pop" -> "🌟"
        "folk" -> "🪕"
        else -> "🎵"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistScreen(
    uiState: PlayerUiState,
    onCreatePlaylist: (String) -> Unit,
    onPlaylistSelected: (Long) -> Unit,
    onGenreSelected: (String?) -> Unit,
    onBackToPlaylists: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (uiState.activePlaylistId == null && uiState.selectedGenre == null) {
            // PLAYLISTS MAIN TAB LIST
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "HARDWARE PLAYLIST MATRIX",
                    color = palette.secondaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                // SMART GENRE PLAYLISTS
                if (uiState.distinctGenres.isNotEmpty()) {
                    Text(
                        text = "SMART GENRE PLAYLISTS",
                        color = palette.secondaryAccent.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        uiState.distinctGenres.forEach { genre ->
                            val songCount = uiState.tracksList.count { it.genre.equals(genre, ignoreCase = true) }
                            val icon = getGenreIcon(genre)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.2.dp, palette.secondaryAccent.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                    .clickable { onGenreSelected(genre) },
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F13))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = icon, fontSize = 16.sp)
                                        Column {
                                            Text(
                                                text = genre.uppercase(),
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                text = "DYNAMIC HARDWARE GROUPING",
                                                color = palette.secondaryAccent.copy(alpha = 0.6f),
                                                fontSize = 8.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$songCount SONGS",
                                        color = palette.neonAccent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Text(
                        text = "USER PLAYLISTS",
                        color = palette.secondaryAccent.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (uiState.playlistsList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .background(Color(0xFF0F0F13))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "NO DATABANK PLAYLISTS FOUND",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Sync tracks to static playlists. Pure EEPROM storage bypass.",
                                color = Color.White.copy(alpha = 0.3f),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 13.sp
                            )
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.neonAccent),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.testTag("cue_create_playlist_btn")
                            ) {
                                Text("INITIALIZE NEW PLAYLIST", color = Color.Black, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.playlistsList) { playlist ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.2.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .testTag("playlist_card_${playlist.name}"),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F13)),
                                onClick = { onPlaylistSelected(playlist.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = playlist.name.uppercase(),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "STORAGE MAP PATH // DB_IDX ${playlist.id}",
                                            color = palette.secondaryAccent,
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Open Playlist",
                                        tint = palette.neonAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Create Playlist FAB Button
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = palette.neonAccent,
                contentColor = Color.Black,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("create_playlist_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Create Playlist")
            }

        } else {
            // PLAYLIST DETAILS TAB VIEW SCREEN
            val activePlaylistName = when {
                uiState.activePlaylistId != null -> uiState.playlistsList.find { it.id == uiState.activePlaylistId }?.name ?: "PLAYLIST"
                uiState.selectedGenre != null -> "${getGenreIcon(uiState.selectedGenre)} ${uiState.selectedGenre}"
                else -> "PLAYLIST"
            }
            val subtitleText = when {
                uiState.activePlaylistId != null -> "DATABASE FILEMAP INDEX ID: ${uiState.activePlaylistId} // LOSSLESS SYNCED"
                uiState.selectedGenre != null -> "DYNAMIC SMART GENRE PLAYLIST // READ-ONLY"
                else -> ""
            }

            // Filter songs in real-time based on query
            val filteredSongs = remember(uiState.playlistSongs, searchQuery) {
                if (searchQuery.isBlank()) {
                    uiState.playlistSongs
                } else {
                    uiState.playlistSongs.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.artist.contains(searchQuery, ignoreCase = true) ||
                        it.album.contains(searchQuery, ignoreCase = true)
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBackToPlaylists,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black)
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = palette.neonAccent)
                    }

                    Column {
                        Text(
                            text = activePlaylistName.uppercase(),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = subtitleText,
                            color = palette.secondaryAccent,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "SEARCH PLAYLIST TRACKS...",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = palette.neonAccent
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear",
                                    tint = palette.neonAccent
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonAccent,
                        unfocusedBorderColor = palette.neonAccent.copy(alpha = 0.3f),
                        focusedContainerColor = Color(0xFF0F0F13),
                        unfocusedContainerColor = Color(0xFF0F0F13),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = palette.neonAccent
                    ),
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                )

                if (filteredSongs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .background(Color(0xFF0F0F13))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (searchQuery.isNotEmpty()) "NO MATCHING SONGS FOUND" else "PLAYLIST IS EMPTY",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    // Compute letters and index mapping for alphabetical fast scrolling
                    val availableLetters = remember(filteredSongs) {
                        filteredSongs.map { it.title.firstOrNull()?.uppercaseChar() ?: '#' }.toSet()
                    }
                    val letterIndexMap = remember(filteredSongs) {
                        val map = mutableMapOf<Char, Int>()
                        filteredSongs.forEachIndexed { index, song ->
                            val letter = song.title.firstOrNull()?.uppercaseChar() ?: '#'
                            if (letter !in map) map[letter] = index
                        }
                        map
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(end = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredSongs) { song ->
                                val isSelected = uiState.currentTrack.id == song.id

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isSelected) palette.neonAccent.copy(alpha = 0.08f) else Color(0xFF0F0F13))
                                        .border(
                                            width = if (isSelected) 1.dp else 0.5.dp,
                                            color = if (isSelected) palette.neonAccent.copy(alpha = 0.8f) else palette.neonAccent.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .combinedClickable(
                                            onClick = { onPlayTrack(song) },
                                            onLongClick = {
                                                if (uiState.activePlaylistId != null) {
                                                    onRemoveTrackFromPlaylist(uiState.activePlaylistId, song.id.toLong())
                                                    Toast.makeText(context, "Removed track from playlist", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("playlist_song_row_${song.title}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(0.75f)) {
                                            Text(
                                                text = song.title,
                                                color = if (isSelected) palette.neonAccent else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "${song.artist} // ${song.genre}",
                                                color = Color.White.copy(alpha = 0.5f),
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace,
                                                maxLines = 1
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .background(palette.secondaryAccent.copy(alpha = 0.1f))
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = song.fileSize,
                                                    color = palette.secondaryAccent,
                                                    fontSize = 8.sp,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }

                                            if (uiState.activePlaylistId != null) {
                                                IconButton(
                                                    onClick = {
                                                        onRemoveTrackFromPlaylist(uiState.activePlaylistId, song.id.toLong())
                                                        Toast.makeText(context, "Removed track from playlist", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Remove song",
                                                        tint = Color.Red.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (availableLetters.isNotEmpty()) {
                            AlphabetScroller(
                                availableLetters = availableLetters,
                                onLetterSelected = { letter ->
                                    letterIndexMap[letter]?.let { index ->
                                        coroutineScope.launch {
                                            lazyListState.scrollToItem(index)
                                        }
                                    }
                                },
                                palette = palette,
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                        }
                    }
                }
            }
        }
    }

    // CREATE PLAYLIST DIALOG (Standard dark AlertDialog)
    if (showCreateDialog) {
        var playlistNameInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Text(
                    text = "CREATE PLAYLIST",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter a name for the new playlist:",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    OutlinedTextField(
                        value = playlistNameInput,
                        onValueChange = { playlistNameInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_playlist_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.neonAccent,
                            unfocusedBorderColor = Color.DarkGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.Black,
                            unfocusedContainerColor = Color.Black
                        ),
                        placeholder = { Text("Playlist Name", color = Color.Gray) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (playlistNameInput.isNotBlank()) {
                            onCreatePlaylist(playlistNameInput.trim())
                            showCreateDialog = false
                            Toast.makeText(context, "Playlist created", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = playlistNameInput.isNotBlank()
                ) {
                    Text(
                        text = "Create",
                        color = if (playlistNameInput.isNotBlank()) palette.neonAccent else Color.Gray,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(
                        text = "Cancel",
                        color = palette.neonAccent.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            containerColor = Color(0xFF0F0F13),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.border(1.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
        )
    }
}
