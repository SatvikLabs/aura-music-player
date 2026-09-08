package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Track
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState

@Composable
fun ArtistDetailScreen(
    artistName: String,
    tracks: List<Track>,
    uiState: PlayerUiState,
    onBack: () -> Unit,
    onTrackSelected: (Track) -> Unit,
    onAddTrackToPlaylist: (Long, Long, (String) -> Unit) -> Unit,
    onAddTracksToPlaylist: (Long, List<Long>, (String, Int) -> Unit) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddAllToQueue: (List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val filteredTracks = remember(tracks, searchQuery) {
        if (searchQuery.isBlank()) {
            tracks
        } else {
            tracks.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.album.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    // Group by album for sub-sections
    val albumGroups = remember(filteredTracks) {
        filteredTracks.groupBy { it.album }.toSortedMap()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row: Back + Artist Name
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.neonAccent.copy(alpha = 0.1f))
                    .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.neonAccent,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ARTIST // PROFILE INDEX",
                    color = palette.secondaryAccent,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = artistName.uppercase(),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        }

        // Stats Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF0F0F13))
                .border(0.5.dp, palette.neonAccent.copy(alpha = 0.2f), RoundedCornerShape(3.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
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
                        text = "${tracks.size} TRACKS",
                        color = palette.neonAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${albumGroups.size} ALBUMS",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Play All button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.neonAccent.copy(alpha = 0.15f))
                    .border(1.dp, palette.neonAccent, RoundedCornerShape(3.dp))
                    .clickable {
                        if (tracks.isNotEmpty()) {
                            onTrackSelected(tracks.first())
                            onAddAllToQueue(tracks.drop(1))
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play All",
                        tint = palette.neonAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "PLAY ALL",
                        color = palette.neonAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("SEARCH ARTIST TRACKS...", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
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

        Spacer(modifier = Modifier.height(4.dp))

        // Compute flat index map for AlphabetScroller
        // Each album group = 1 header item + N track items
        val flatItems = remember(albumGroups) {
            val list = mutableListOf<Pair<String, Track?>>()
            albumGroups.forEach { (albumName, albumTracks) ->
                list.add(albumName to null) // header
                albumTracks.forEach { track -> list.add("" to track) }
            }
            list
        }
        val availableLetters = remember(flatItems) {
            flatItems.filter { it.second != null }
                .map { it.second!!.title.firstOrNull()?.uppercaseChar() ?: '#' }
                .toSet()
        }
        val letterIndexMap = remember(flatItems) {
            val map = mutableMapOf<Char, Int>()
            flatItems.forEachIndexed { index, (_, track) ->
                if (track != null) {
                    val letter = track.title.firstOrNull()?.uppercaseChar() ?: '#'
                    if (letter !in map) map[letter] = index
                }
            }
            map
        }

        // Track list grouped by album with AlphabetScroller overlay
        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize().padding(end = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                albumGroups.forEach { (albumName, albumTracks) ->
                    // Album section header
                    item(key = "header_$albumName") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(14.dp)
                                    .background(palette.secondaryAccent)
                            )
                            Text(
                                text = albumName.uppercase(),
                                color = palette.secondaryAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                            Text(
                                text = "(${albumTracks.size})",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    items(albumTracks, key = { "track_${it.id}" }) { track ->
                        var showMenu by remember { mutableStateOf(false) }
                        val isCurrentTrack = uiState.currentTrack.id == track.id

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (isCurrentTrack) palette.neonAccent.copy(alpha = 0.08f)
                                    else Color(0xFF0F0F13)
                                )
                                .border(
                                    0.5.dp,
                                    if (isCurrentTrack) palette.neonAccent.copy(alpha = 0.4f)
                                    else palette.neonAccent.copy(alpha = 0.08f),
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable { onTrackSelected(track) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title.uppercase(),
                                    color = if (isCurrentTrack) palette.neonAccent else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${track.durationFormatted} // ${track.sampleRate}",
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Options",
                                        tint = Color.White.copy(alpha = 0.5f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Play Next", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                        onClick = {
                                            onPlayNext(track)
                                            showMenu = false
                                            Toast.makeText(context, "\"${track.title}\" queued next", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Add to Queue", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                        onClick = {
                                            onAddToQueue(track)
                                            showMenu = false
                                            Toast.makeText(context, "\"${track.title}\" added to queue", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    // Add to playlist submenu
                                    if (uiState.playlistsList.isNotEmpty()) {
                                        uiState.playlistsList.forEach { playlist ->
                                            DropdownMenuItem(
                                                text = { Text("Add to ${playlist.name}", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                                onClick = {
                                                    onAddTrackToPlaylist(playlist.id, track.id.toLong()) { plName ->
                                                        Toast.makeText(context, "Added to $plName", Toast.LENGTH_SHORT).show()
                                                    }
                                                    showMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AlphabetScroller overlay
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
