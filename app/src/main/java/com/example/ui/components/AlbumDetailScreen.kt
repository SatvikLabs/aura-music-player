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
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState

@Composable
fun AlbumDetailScreen(
    albumName: String,
    albumId: Long?,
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
                it.artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    // Resolve album art model
    val artModel = remember(tracks, albumId) {
        val firstTrackWithCachedArt = tracks.firstOrNull { track ->
            java.io.File(context.cacheDir, "album_art_${track.id}.jpg").exists()
        }
        if (firstTrackWithCachedArt != null) {
            java.io.File(context.cacheDir, "album_art_${firstTrackWithCachedArt.id}.jpg")
        } else {
            albumId?.let { albId ->
                android.content.ContentUris.withAppendedId(
                    android.net.Uri.parse("content://media/external/audio/albumart"),
                    albId
                ).toString()
            }
        }
    }

    val totalDuration = remember(tracks) {
        val totalSec = tracks.sumOf { it.durationSeconds }
        val hrs = totalSec / 3600
        val mins = (totalSec % 3600) / 60
        if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
    }

    val albumArtist = remember(tracks) {
        tracks.map { it.artist }.distinct().joinToString(", ")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Back Button Row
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
                    text = "ALBUM // DISC INDEX",
                    color = palette.secondaryAccent,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = albumName.uppercase(),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2
                )
            }
        }

        // Album Art + Metadata Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(0.5.dp, palette.neonAccent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Art
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black)
                    .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (artModel != null) {
                    AsyncImage(
                        model = artModel,
                        contentDescription = albumName,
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

            // Album Metadata
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = albumArtist.uppercase(),
                    color = palette.secondaryAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(palette.neonAccent.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${tracks.size} TRACKS",
                            color = palette.neonAccent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(palette.secondaryAccent.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = totalDuration.uppercase(),
                            color = palette.secondaryAccent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Play All / Add All to Queue Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play All",
                                tint = palette.neonAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "PLAY",
                                color = palette.neonAccent,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.secondaryAccent.copy(alpha = 0.1f))
                            .border(1.dp, palette.secondaryAccent.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                            .clickable {
                                onAddAllToQueue(tracks)
                                Toast.makeText(context, "${tracks.size} tracks queued", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "QUEUE ALL",
                            color = palette.secondaryAccent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.neonAccent.copy(alpha = 0.15f))
        )

        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("SEARCH ALBUM TRACKS...", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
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

        // Alphabet index maps for scroller
        val availableLetters = remember(filteredTracks) {
            filteredTracks.map { it.title.firstOrNull()?.uppercaseChar() ?: '#' }.toSet()
        }
        val letterIndexMap = remember(filteredTracks) {
            val map = mutableMapOf<Char, Int>()
            filteredTracks.forEachIndexed { index, track ->
                val letter = track.title.firstOrNull()?.uppercaseChar() ?: '#'
                if (letter !in map) map[letter] = index
            }
            map
        }

        // Track List with AlphabetScroller overlay
        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize().padding(end = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filteredTracks, key = { "album_track_${it.id}" }) { track ->
                    var showMenu by remember { mutableStateOf(false) }
                    val isCurrentTrack = uiState.currentTrack.id == track.id
                    val trackIndex = tracks.indexOf(track) + 1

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
                        // Track number
                        Text(
                            text = String.format(java.util.Locale.US, "%02d", trackIndex),
                            color = if (isCurrentTrack) palette.neonAccent else Color.White.copy(alpha = 0.3f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(24.dp)
                        )

                        Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(
                                text = track.title.uppercase(),
                                color = if (isCurrentTrack) palette.neonAccent else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                            Text(
                                text = "${track.durationFormatted} // ${track.sampleRate} // ${track.bitDepth}",
                                color = Color.White.copy(alpha = 0.35f),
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
