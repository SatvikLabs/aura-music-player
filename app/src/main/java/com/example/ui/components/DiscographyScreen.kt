package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.example.ui.components.AlphabetScroller

data class AlbumItem(
    val name: String,
    val albumId: Long?,
    val artist: String,
    val tracks: List<Track>
)

data class ArtistItem(
    val name: String,
    val tracks: List<Track>
)

@Composable
fun DiscographyScreen(
    uiState: PlayerUiState,
    onTrackSelected: (Track) -> Unit,
    onScanClick: () -> Unit,
    onAddTrackToPlaylist: (Long, Long, (String) -> Unit) -> Unit,
    onAddTracksToPlaylist: (Long, List<Long>, (String, Int) -> Unit) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddAllToQueue: (List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeViewTab by remember { mutableStateOf("ALBUMS") } // ALBUMS, SONGS, ARTISTS
    
    // Sub-view drilldown state
    var selectedArtistName by remember { mutableStateOf<String?>(null) }
    var selectedAlbumName by remember { mutableStateOf<String?>(null) }
    
    // Search Query State
    var searchQuery by remember { mutableStateOf("") }

    // Grouping logic in memory
    val albumsList = remember(uiState.tracksList) {
        uiState.tracksList.groupBy { it.album }
            .map { (albumName, tracks) ->
                AlbumItem(
                    name = albumName,
                    albumId = tracks.firstOrNull { it.albumId != null }?.albumId ?: tracks.firstOrNull()?.albumId,
                    artist = tracks.firstOrNull()?.artist ?: "Unknown Artist",
                    tracks = tracks
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val artistsList = remember(uiState.tracksList) {
        uiState.tracksList.groupBy { it.artist }
            .map { (artistName, tracks) ->
                ArtistItem(
                    name = artistName,
                    tracks = tracks
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    when {
        selectedArtistName != null -> {
            val artistName = selectedArtistName!!
            val artistTracks = remember(uiState.tracksList, artistName) {
                uiState.tracksList.filter { it.artist == artistName }
            }
            ArtistDetailScreen(
                artistName = artistName,
                tracks = artistTracks,
                uiState = uiState,
                onBack = { selectedArtistName = null },
                onTrackSelected = onTrackSelected,
                onAddTrackToPlaylist = onAddTrackToPlaylist,
                onAddTracksToPlaylist = onAddTracksToPlaylist,
                onAddToQueue = onAddToQueue,
                onAddAllToQueue = onAddAllToQueue,
                onPlayNext = onPlayNext,
                palette = palette
            )
        }
        selectedAlbumName != null -> {
            val albumName = selectedAlbumName!!
            val albumTracks = remember(uiState.tracksList, albumName) {
                uiState.tracksList.filter { it.album == albumName }
            }
            val albumId = albumTracks.firstOrNull()?.albumId
            AlbumDetailScreen(
                albumName = albumName,
                albumId = albumId,
                tracks = albumTracks,
                uiState = uiState,
                onBack = { selectedAlbumName = null },
                onTrackSelected = onTrackSelected,
                onAddTrackToPlaylist = onAddTrackToPlaylist,
                onAddTracksToPlaylist = onAddTracksToPlaylist,
                onAddToQueue = onAddToQueue,
                onAddAllToQueue = onAddAllToQueue,
                onPlayNext = onPlayNext,
                palette = palette
            )
        }
        else -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Segment
                Text(
                    text = "AURA DISCOGRAPHY CORE INDEX / AUDIO MATRIX",
                    color = palette.secondaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                // Segmented Controls Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("ALBUMS", "SONGS", "ARTISTS").forEach { tab ->
                        val isSelected = activeViewTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isSelected) palette.neonAccent else Color(0xFF131317))
                                .border(
                                    1.dp,
                                    if (isSelected) palette.neonAccent else palette.neonAccent.copy(alpha = 0.2f),
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable { activeViewTab = tab }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab,
                                color = if (isSelected) Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Router Views
                when (activeViewTab) {
                    "ALBUMS" -> {
                        val filteredAlbums = remember(albumsList, searchQuery) {
                            if (searchQuery.isBlank()) {
                                albumsList
                            } else {
                                albumsList.filter {
                                    it.name.contains(searchQuery, ignoreCase = true) ||
                                    it.artist.contains(searchQuery, ignoreCase = true)
                                }
                            }
                        }
                        
                        val gridState = rememberLazyGridState()
                        val coroutineScope = rememberCoroutineScope()
                        val availableLetters = remember(filteredAlbums) {
                            filteredAlbums.mapNotNull { it.name.firstOrNull()?.uppercaseChar() }.toSet()
                        }
                        val letterIndexMap = remember(filteredAlbums) {
                            val map = mutableMapOf<Char, Int>()
                            filteredAlbums.forEachIndexed { index, album ->
                                val firstChar = album.name.firstOrNull()?.uppercaseChar() ?: '#'
                                if (!map.containsKey(firstChar)) {
                                    map[firstChar] = index
                                }
                            }
                            map
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            TextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("SEARCH ALBUMS BY SEGMENT", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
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

                            if (filteredAlbums.isEmpty()) {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (searchQuery.isNotEmpty()) "NO MATCHING ALBUMS FOUND" else "NO ALBUM ASSETS LOADED",
                                        color = Color.Gray,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            } else {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    LazyVerticalGrid(
                                        state = gridState,
                                        columns = GridCells.Fixed(2),
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(filteredAlbums) { album ->
                                            var artModel by remember(album) { mutableStateOf<Any?>(null) }
                                            LaunchedEffect(album) {
                                                withContext(Dispatchers.IO) {
                                                    val firstTrackWithArt = album.tracks.firstOrNull { track ->
                                                        java.io.File(context.cacheDir, "album_art_${track.id}.jpg").exists()
                                                    }
                                                    artModel = if (firstTrackWithArt != null) {
                                                        java.io.File(context.cacheDir, "album_art_${firstTrackWithArt.id}.jpg")
                                                    } else {
                                                        album.albumId?.let { albId ->
                                                            android.content.ContentUris.withAppendedId(
                                                                android.net.Uri.parse("content://media/external/audio/albumart"),
                                                                albId
                                                            ).toString()
                                                        }
                                                    }
                                                }
                                            }

                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F13)),
                                                border = BorderStroke(0.5.dp, palette.neonAccent.copy(alpha = 0.15f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { selectedAlbumName = album.name }
                                                    .testTag("album_grid_card_${album.name}")
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .aspectRatio(1f)
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(Color.Black),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (artModel != null) {
                                                            AsyncImage(
                                                                model = artModel,
                                                                contentDescription = album.name,
                                                                modifier = Modifier.fillMaxSize(),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Default.Album,
                                                                contentDescription = "No Art",
                                                                tint = palette.secondaryAccent.copy(alpha = 0.5f),
                                                                modifier = Modifier.size(48.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = album.name.uppercase(),
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = FontFamily.Monospace,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = album.artist.uppercase(),
                                                        color = Color.Gray,
                                                        fontSize = 9.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "${album.tracks.size} TRACKS",
                                                        color = palette.neonAccent,
                                                        fontSize = 8.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (availableLetters.isNotEmpty()) {
                                        AlphabetScroller(
                                            availableLetters = availableLetters,
                                            onLetterSelected = { letter ->
                                                val targetIndex = letterIndexMap[letter] ?: letterIndexMap.entries.find { it.key >= letter }?.value
                                                if (targetIndex != null) {
                                                    coroutineScope.launch {
                                                        gridState.scrollToItem(targetIndex)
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
                    "SONGS" -> {
                        // Real-time Search Input Field
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("SEARCH DATABASE BY SEGMENT", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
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

                        val filteredTracks = remember(uiState.tracksList, searchQuery) {
                            if (searchQuery.isBlank()) {
                                uiState.tracksList
                            } else {
                                uiState.tracksList.filter {
                                    it.title.contains(searchQuery, ignoreCase = true) ||
                                    it.artist.contains(searchQuery, ignoreCase = true) ||
                                    it.album.contains(searchQuery, ignoreCase = true)
                                }
                            }
                        }

                        // Reusing the robust PlaylistDeck for listing flat songs
                        PlaylistDeck(
                            currentTrack = uiState.currentTrack,
                            isPlaying = uiState.isPlaying,
                            tracksList = filteredTracks,
                            playlistsList = uiState.playlistsList,
                            onTrackSelected = onTrackSelected,
                            onScanClick = onScanClick,
                            onAddClick = { song ->
                                onAddTrackToPlaylist(uiState.playlistsList.firstOrNull()?.id ?: 0, song.id.toLong()) { _ -> }
                            },
                            onAddTracksToPlaylist = onAddTracksToPlaylist,
                            onAddToQueue = onAddToQueue,
                            onPlayNext = onPlayNext,
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            showAlphabetScroller = true
                        )
                    }
                    "ARTISTS" -> {
                        val filteredArtists = remember(artistsList, searchQuery) {
                            if (searchQuery.isBlank()) {
                                artistsList
                            } else {
                                artistsList.filter {
                                    it.name.contains(searchQuery, ignoreCase = true)
                                }
                            }
                        }

                        val artistsListState = rememberLazyListState()
                        val coroutineScope = rememberCoroutineScope()
                        val availableLetters = remember(filteredArtists) {
                            filteredArtists.mapNotNull { it.name.firstOrNull()?.uppercaseChar() }.toSet()
                        }
                        val letterIndexMap = remember(filteredArtists) {
                            val map = mutableMapOf<Char, Int>()
                            filteredArtists.forEachIndexed { index, artist ->
                                val firstChar = artist.name.firstOrNull()?.uppercaseChar() ?: '#'
                                if (!map.containsKey(firstChar)) {
                                    map[firstChar] = index
                                }
                            }
                            map
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            TextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("SEARCH ARTISTS BY SEGMENT", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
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

                            if (filteredArtists.isEmpty()) {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (searchQuery.isNotEmpty()) "NO MATCHING ARTISTS FOUND" else "NO ARTIST ASSETS LOADED",
                                        color = Color.Gray,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            } else {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    LazyColumn(
                                        state = artistsListState,
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(filteredArtists) { artist ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xFF0F0F13))
                                                    .border(0.5.dp, palette.neonAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                    .clickable { selectedArtistName = artist.name }
                                                    .padding(10.dp)
                                                    .testTag("artist_row_${artist.name}")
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
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                        Column {
                                                            Text(
                                                                text = artist.name.uppercase(),
                                                                color = Color.White,
                                                                fontSize = 14.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = FontFamily.Monospace
                                                            )
                                                            Text(
                                                                text = "DATABASE IDENTIFIER SEGMENT",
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
                                                            text = "${artist.tracks.size} TRACKS",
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

                                    if (availableLetters.isNotEmpty()) {
                                        AlphabetScroller(
                                            availableLetters = availableLetters,
                                            onLetterSelected = { letter ->
                                                val targetIndex = letterIndexMap[letter] ?: letterIndexMap.entries.find { it.key >= letter }?.value
                                                if (targetIndex != null) {
                                                    coroutineScope.launch {
                                                        artistsListState.scrollToItem(targetIndex)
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
    }
}
