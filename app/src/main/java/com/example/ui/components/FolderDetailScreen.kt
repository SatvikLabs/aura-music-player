package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.ui.components.AlphabetScroller

@Composable
fun FolderBrowsingScreen(
    uiState: PlayerUiState,
    onFolderSelected: (String) -> Unit,
    onClearSelectedFolder: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onAddTrackToPlaylist: (Long, Long, (String) -> Unit) -> Unit,
    onAddTracksToPlaylist: (Long, List<Long>, (String, Int) -> Unit) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddAllToQueue: (List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onLoadSongsByArtist: (String, String) -> Unit,
    onLoadSongsByAlbum: (String, String) -> Unit,
    onCreatePlaylistFromFolder: (String, List<Track>, String, (String) -> Unit) -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var songForPlaylistDialog by remember { mutableStateOf<Track?>(null) }
    var batchPlaylistDialog by remember { mutableStateOf(false) }
    var showDuplicatePlaylistDialog by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf("Artists") }
    var selectedArtist by remember { mutableStateOf<String?>(null) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }

    var multiSelectMode by remember { mutableStateOf(false) }
    val selectedSongs = remember { mutableStateListOf<Long>() }
    var searchQuery by remember { mutableStateOf("") }

    // Reset drill-down selections when selected folder changes
    LaunchedEffect(uiState.selectedFolder) {
        selectedArtist = null
        selectedAlbum = null
        multiSelectMode = false
        selectedSongs.clear()
        searchQuery = ""
    }

    // Reset deep selection mode when drill-down state changes
    LaunchedEffect(selectedArtist, selectedAlbum) {
        multiSelectMode = false
        selectedSongs.clear()
        searchQuery = ""
    }

    // Trigger Room DB queries when deep selections are set
    LaunchedEffect(uiState.selectedFolder, selectedArtist) {
        val folder = uiState.selectedFolder
        val artist = selectedArtist
        if (folder != null && artist != null) {
            onLoadSongsByArtist(folder, artist)
        }
    }

    LaunchedEffect(uiState.selectedFolder, selectedAlbum) {
        val folder = uiState.selectedFolder
        val album = selectedAlbum
        if (folder != null && album != null) {
            onLoadSongsByAlbum(folder, album)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (uiState.selectedFolder == null) {
            // STEP 1: FOLDER MAIN LIST SCREEN
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "LOCAL HARDWARE FILE TREES",
                    color = palette.secondaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                if (uiState.foldersMap.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .background(Color(0xFF0F0F13))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "NO FILES DISCOVERED // TAP RE-INDEX IN LIBRARY",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.foldersMap.keys.toList()) { folderName ->
                            val tracks = uiState.foldersMap[folderName] ?: emptyList()
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.2.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .testTag("folder_card_${folderName}"),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F13)),
                                onClick = { onFolderSelected(folderName) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = "Folder",
                                            tint = palette.neonAccent,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column {
                                            Text(
                                                text = folderName.uppercase(),
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                text = "SECTOR BLOCK MOUNTED // ${tracks.size} LOSSLESS SUB-STREAMS",
                                                color = palette.secondaryAccent,
                                                fontSize = 8.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Open Folder",
                                        tint = palette.neonAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // FOLDER DETAIL SCREEN
            val folderName = uiState.selectedFolder
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (selectedArtist != null) {
                                selectedArtist = null
                            } else if (selectedAlbum != null) {
                                selectedAlbum = null
                            } else {
                                onClearSelectedFolder()
                            }
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black)
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.neonAccent)
                    }

                    Column {
                        Text(
                            text = if (selectedArtist != null) {
                                "ARTIST: ${selectedArtist?.uppercase()}"
                            } else if (selectedAlbum != null) {
                                "ALBUM: ${selectedAlbum?.uppercase()}"
                            } else {
                                folderName.uppercase()
                            },
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                        Text(
                            text = if (selectedArtist != null || selectedAlbum != null) {
                                "FILTERED DIRECTORY TRACK RESOLVER"
                            } else {
                                "DIRECTORY SEARCH SECTOR"
                            },
                            color = palette.secondaryAccent,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (selectedArtist == null && selectedAlbum == null) {
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                val folder = uiState.selectedFolder ?: ""
                                val exists = uiState.playlistsList.any { it.name.equals(folder, ignoreCase = true) }
                                if (exists) {
                                    showDuplicatePlaylistDialog = true
                                } else {
                                    onCreatePlaylistFromFolder(folder, uiState.selectedFolderSongs, "NEW") { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Black,
                                contentColor = palette.neonAccent
                            ),
                            border = BorderStroke(1.dp, palette.neonAccent.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(36.dp).testTag("create_playlist_from_folder")
                        ) {
                            Text(
                                text = "CREATE PLAYLIST",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                if (selectedArtist == null && selectedAlbum == null) {
                    // STEP 1-A: Toggle Buttons (Artists & Albums)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { viewMode = "Artists" },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("toggle_artists"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (viewMode == "Artists") palette.neonAccent else Color(0xFF0F0F13)
                            ),
                            border = BorderStroke(1.dp, if (viewMode == "Artists") palette.neonAccent else palette.neonAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Artists Mode",
                                    tint = if (viewMode == "Artists") Color.Black else palette.neonAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "ARTISTS",
                                    color = if (viewMode == "Artists") Color.Black else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Button(
                            onClick = { viewMode = "Albums" },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("toggle_albums"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (viewMode == "Albums") palette.neonAccent else Color(0xFF0F0F13)
                            ),
                            border = BorderStroke(1.dp, if (viewMode == "Albums") palette.neonAccent else palette.neonAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Album,
                                    contentDescription = "Albums Mode",
                                    tint = if (viewMode == "Albums") Color.Black else palette.neonAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "ALBUMS",
                                    color = if (viewMode == "Albums") Color.Black else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Button(
                            onClick = { viewMode = "Songs" },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("toggle_songs"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (viewMode == "Songs") palette.neonAccent else Color(0xFF0F0F13)
                            ),
                            border = BorderStroke(1.dp, if (viewMode == "Songs") palette.neonAccent else palette.neonAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Songs Mode",
                                    tint = if (viewMode == "Songs") Color.Black else palette.neonAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "SONGS",
                                    color = if (viewMode == "Songs") Color.Black else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Display list of Artists or Albums
                    if (viewMode == "Artists") {
                        val groupedByArtist = remember(uiState.selectedFolderSongs) {
                            uiState.selectedFolderSongs.groupBy { it.artist }
                        }

                        if (groupedByArtist.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "NO ARTIST INDEX FOUND",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(groupedByArtist.keys.toList()) { artistName ->
                                    val count = groupedByArtist[artistName]?.size ?: 0
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF0F0F13))
                                            .border(0.5.dp, palette.neonAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                            .clickable { selectedArtist = artistName }
                                            .padding(14.dp)
                                            .testTag("artist_card_$artistName")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = "Artist",
                                                    tint = palette.secondaryAccent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = artistName.uppercase(),
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                    Text(
                                                        text = "DATABASE IDENTIFIER INDEX",
                                                        color = Color.White.copy(alpha = 0.4f),
                                                        fontSize = 8.sp,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .background(palette.neonAccent.copy(alpha = 0.1f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "$count STREAMS",
                                                    color = palette.neonAccent,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (viewMode == "Albums") {
                        // Group by Album metadata
                        val groupedByAlbum = remember(uiState.selectedFolderSongs) {
                            uiState.selectedFolderSongs.groupBy { it.album ?: "Unknown Album" }
                        }

                        if (groupedByAlbum.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "NO ALBUM INDEX FOUND",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(groupedByAlbum.keys.toList()) { albumName ->
                                    val songsInAlbum = groupedByAlbum[albumName] ?: emptyList()
                                    val count = songsInAlbum.size
                                    val representativeTrack = songsInAlbum.firstOrNull()

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF0F0F13))
                                            .border(0.5.dp, palette.neonAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                            .clickable { selectedAlbum = albumName }
                                            .padding(10.dp)
                                            .testTag("album_card_$albumName")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Album Art image loading cleanly by album ID ContentUri or cache file
                                                var model by remember(representativeTrack) { mutableStateOf<Any?>(null) }
                                                LaunchedEffect(representativeTrack) {
                                                    if (representativeTrack != null) {
                                                        withContext(Dispatchers.IO) {
                                                            val cacheFile = java.io.File(context.cacheDir, "album_art_${representativeTrack.id}.jpg")
                                                            model = if (cacheFile.exists()) {
                                                                cacheFile
                                                            } else {
                                                                representativeTrack.albumId?.let { albId ->
                                                                    android.content.ContentUris.withAppendedId(
                                                                        android.net.Uri.parse("content://media/external/audio/albumart"),
                                                                        albId
                                                                    ).toString()
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        model = null
                                                    }
                                                }

                                                if (model != null) {
                                                    AsyncImage(
                                                        model = model,
                                                        contentDescription = "Album Artwork Model",
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .border(0.5.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(3.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(Color.Black)
                                                            .border(0.5.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(3.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Album,
                                                            contentDescription = "No Art",
                                                            tint = palette.secondaryAccent.copy(alpha = 0.6f),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }

                                                Column {
                                                    Text(
                                                        text = albumName.uppercase(),
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = FontFamily.Monospace,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "TOTAL COMPILATION SEGMENT",
                                                        color = Color.White.copy(alpha = 0.4f),
                                                        fontSize = 8.sp,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .background(palette.secondaryAccent.copy(alpha = 0.1f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "$count TRACKS",
                                                    color = palette.secondaryAccent,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Songs Tab Content (Requirement 1)
                        val folderSongs = uiState.selectedFolderSongs
                        if (folderSongs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "NO TRACKS FOUND",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        } else {
                            val lazyListState = rememberLazyListState()
                            val coroutineScope = rememberCoroutineScope()
                            val availableLetters = remember(folderSongs) {
                                folderSongs.mapNotNull { it.title.firstOrNull()?.uppercaseChar() }.toSet()
                            }
                            val letterIndexMap = remember(folderSongs) {
                                val map = mutableMapOf<Char, Int>()
                                folderSongs.forEachIndexed { index, track ->
                                    val firstChar = track.title.firstOrNull()?.uppercaseChar() ?: '#'
                                    if (!map.containsKey(firstChar)) {
                                        map[firstChar] = index
                                    }
                                }
                                map
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                LazyColumn(
                                    state = lazyListState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(folderSongs) { song ->
                                        val isSelected = uiState.currentTrack.id == song.id
                                        val isChecked = selectedSongs.contains(song.id.toLong())

                                        FolderSongRow(
                                            song = song,
                                            isSelected = isSelected,
                                            isChecked = isChecked,
                                            multiSelectMode = multiSelectMode,
                                            palette = palette,
                                            onPlayTrack = onPlayTrack,
                                            onAddToQueue = onAddToQueue,
                                            onAddAllToQueue = onAddAllToQueue,
                                            onPlayNext = onPlayNext,
                                            onAddToPlaylistClick = { songForPlaylistDialog = it },
                                            onCheckedChange = { checked ->
                                                if (checked) {
                                                    selectedSongs.add(song.id.toLong())
                                                } else {
                                                    selectedSongs.remove(song.id.toLong())
                                                }
                                            },
                                            onMultiSelectStart = { targetSong ->
                                                multiSelectMode = true
                                                selectedSongs.clear()
                                                selectedSongs.add(targetSong.id.toLong())
                                            }
                                        )
                                    }
                                }
                                if (availableLetters.isNotEmpty()) {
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
                    }
                } else {
                    // STEP 1-B: Deep filtered songs view
                    val songsList = if (selectedArtist != null) {
                        uiState.selectedFolderArtistSongs
                    } else {
                        uiState.selectedFolderAlbumSongs
                    }

                    val filteredSongs = remember(songsList, searchQuery) {
                        if (searchQuery.isBlank()) {
                            songsList
                        } else {
                            songsList.filter {
                                it.title.contains(searchQuery, ignoreCase = true) ||
                                it.artist.contains(searchQuery, ignoreCase = true) ||
                                it.album.contains(searchQuery, ignoreCase = true)
                            }
                        }
                    }

                    val lazyListState = rememberLazyListState()
                    val coroutineScope = rememberCoroutineScope()
                    val availableLetters = remember(filteredSongs) {
                        filteredSongs.mapNotNull { it.title.firstOrNull()?.uppercaseChar() }.toSet()
                    }
                    val letterIndexMap = remember(filteredSongs) {
                        val map = mutableMapOf<Char, Int>()
                        filteredSongs.forEachIndexed { index, track ->
                            val firstChar = track.title.firstOrNull()?.uppercaseChar() ?: '#'
                            if (!map.containsKey(firstChar)) {
                                map[firstChar] = index
                            }
                        }
                        map
                    }

                    // Multi-select Control Bar (Issue 6)
                    if (multiSelectMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0F0F13))
                                .border(1.dp, palette.neonAccent, RoundedCornerShape(4.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SELECTED: ${selectedSongs.size}",
                                color = palette.neonAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        songsList.forEach { if (!selectedSongs.contains(it.id.toLong())) selectedSongs.add(it.id.toLong()) }
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("ALL", color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                }
                                TextButton(
                                    onClick = { selectedSongs.clear() },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("CLEAR", color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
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
                                    Text("ADD TO...", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                IconButton(
                                    onClick = {
                                        multiSelectMode = false
                                        selectedSongs.clear()
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Red, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("SEARCH FOLDER TRACKS...", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF0F0F13),
                                unfocusedContainerColor = Color(0xFF0F0F13),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = palette.neonAccent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = palette.neonAccent) },
                            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (filteredSongs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (searchQuery.isNotEmpty()) "NO MATCHING STREAMS" else "NO LOSSLESS SUB-STREAMS FOUND",
                                    color = Color.Gray,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        } else {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                LazyColumn(
                                    state = lazyListState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(filteredSongs) { song ->
                                        val isSelected = uiState.currentTrack.id == song.id
                                        val isChecked = selectedSongs.contains(song.id.toLong())

                                        FolderSongRow(
                                            song = song,
                                            isSelected = isSelected,
                                            isChecked = isChecked,
                                            multiSelectMode = multiSelectMode,
                                            palette = palette,
                                            onPlayTrack = onPlayTrack,
                                            onAddToQueue = onAddToQueue,
                                            onAddAllToQueue = onAddAllToQueue,
                                            onPlayNext = onPlayNext,
                                            onAddToPlaylistClick = { songForPlaylistDialog = it },
                                            onCheckedChange = { checked ->
                                                if (checked) {
                                                    selectedSongs.add(song.id.toLong())
                                                } else {
                                                    selectedSongs.remove(song.id.toLong())
                                                }
                                            },
                                            onMultiSelectStart = { targetSong ->
                                                multiSelectMode = true
                                                selectedSongs.clear()
                                                selectedSongs.add(targetSong.id.toLong())
                                            }
                                        )
                                    }
                                }
                                if (availableLetters.isNotEmpty()) {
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
                    }
                }
            }
        }
    }

    // ADD TARGET SONG TO PLAYLIST SELECTION DIALOG (Step 5 - Single add)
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
                                    .border(1.dp, Color(0xFF003C74))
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

    // ADD MULTIPLE SONGS TO PLAYLIST DIALOG (Issue 6 - Batch add)
    if (batchPlaylistDialog) {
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

    // DUPLICATE PLAYLIST RESOLUTION DIALOG
    if (showDuplicatePlaylistDialog) {
        val folder = uiState.selectedFolder ?: ""
        XPDialog(
            title = "PLAYLIST CONFLICT RESOLVER",
            onDismissRequest = { showDuplicatePlaylistDialog = false },
            dismissButton = {
                XPButton(text = "CANCEL", onClick = { showDuplicatePlaylistDialog = false })
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "A playlist named '$folder' already exists in the database.",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Select resolution protocol:",
                    color = Color.Black.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Button(
                    onClick = {
                        showDuplicatePlaylistDialog = false
                        onCreatePlaylistFromFolder(folder, uiState.selectedFolderSongs, "REPLACE") { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF003C74)),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("REPLACE EXISTING PLAYLIST", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }

                Button(
                    onClick = {
                        showDuplicatePlaylistDialog = false
                        onCreatePlaylistFromFolder(folder, uiState.selectedFolderSongs, "COPY") { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF003C74)),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("CREATE COPY", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}
}

@Composable
fun FolderSongRow(
    song: Track,
    isSelected: Boolean,
    isChecked: Boolean,
    multiSelectMode: Boolean,
    palette: AuraPalette,
    onPlayTrack: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddAllToQueue: (List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToPlaylistClick: (Track) -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onMultiSelectStart: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var model by remember(song) { mutableStateOf<Any?>(null) }
    LaunchedEffect(song) {
        withContext(Dispatchers.IO) {
            val cacheFile = java.io.File(context.cacheDir, "album_art_${song.id}.jpg")
            model = if (cacheFile.exists()) {
                cacheFile
            } else {
                song.albumId?.let { albId ->
                    android.content.ContentUris.withAppendedId(
                        android.net.Uri.parse("content://media/external/audio/albumart"),
                        albId
                    ).toString()
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (isSelected) palette.neonAccent.copy(alpha = 0.08f) else Color(0xFF0F0F13))
            .border(
                width = if (isSelected) 1.dp else 0.5.dp,
                color = if (isSelected) palette.neonAccent.copy(alpha = 0.8f) else palette.neonAccent.copy(alpha = 0.1f),
                shape = RoundedCornerShape(4.dp)
            )
            .clickable {
                if (multiSelectMode) {
                    onCheckedChange(!isChecked)
                } else {
                    onPlayTrack(song)
                }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("folders_song_row_${song.title}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(0.72f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (multiSelectMode) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .border(1.dp, palette.neonAccent, RoundedCornerShape(2.dp))
                            .background(if (isChecked) palette.neonAccent else Color.Transparent)
                            .clickable {
                                onCheckedChange(!isChecked)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isChecked) {
                            Text("✔", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Artwork Thumbnail (Requirement 2)
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = "Song Artwork",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .border(0.5.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black)
                            .border(0.5.dp, palette.secondaryAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Album,
                            contentDescription = "No Art",
                            tint = palette.secondaryAccent.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column {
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
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Duration & File Size
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .background(palette.secondaryAccent.copy(alpha = 0.1f))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = song.durationFormatted,
                            color = palette.secondaryAccent,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .background(palette.secondaryAccent.copy(alpha = 0.05f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = song.fileSize,
                            color = palette.secondaryAccent.copy(alpha = 0.7f),
                            fontSize = 7.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Options Menu
                var showMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(24.dp).testTag("song_menu_btn_${song.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = palette.neonAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(Color(0xFF131317)).border(1.dp, palette.neonAccent.copy(alpha = 0.4f))
                    ) {
                        DropdownMenuItem(
                            text = { Text("ADD TO PLAYLIST", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                            onClick = {
                                showMenu = false
                                onAddToPlaylistClick(song)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("ADD TO QUEUE", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                            onClick = {
                                showMenu = false
                                onAddToQueue(song)
                                Toast.makeText(context, "Added '${song.title}' to play queue", Toast.LENGTH_SHORT).show()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("PLAY NEXT", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                            onClick = {
                                showMenu = false
                                onPlayNext(song)
                                Toast.makeText(context, "'${song.title}' will play next", Toast.LENGTH_SHORT).show()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("MULTI-SELECT", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                            onClick = {
                                showMenu = false
                                onMultiSelectStart(song)
                            }
                        )
                    }
                }
            }
        }
    }
}
