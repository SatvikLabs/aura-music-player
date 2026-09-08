package com.example.ui.components

import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState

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
    onDeletePlaylist: (Long) -> Unit,
    onUpdatePlaylistOrder: (Long, List<Long>) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDuplicatePlaylist: (Long) -> Unit,
    onClearPlaylist: (Long) -> Unit,
    onRemoveTracksFromPlaylist: (Long, List<Long>) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddAllToQueue: (List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<Long?>(null) }
    var showDeletePlaylistDialog by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()

    val isEditMode = uiState.selectedPlaylistSongIds.isNotEmpty()

    BackHandler(enabled = isEditMode || uiState.activePlaylistId != null || uiState.selectedGenre != null) {
        if (isEditMode) {
            onClearSelection()
        } else if (uiState.activePlaylistId != null || uiState.selectedGenre != null) {
            onBackToPlaylists()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            if (uiState.activePlaylistId == null && uiState.selectedGenre == null) {
                // --- PLAYLIST BROWSER (Module Style) ---
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    // HUD HEADER
                    AuraFrame(
                        borderColor = palette.neonAccent.copy(alpha = 0.5f),
                        borderWidth = 1.5.dp,
                        padding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "AURA // PLAYLIST_KERNEL",
                                    color = palette.neonAccent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "MOUNTED_SEQUENCES: ${uiState.playlistsList.size} // READY",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            IconButton(
                                onClick = { showCreateDialog = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.neonAccent.copy(alpha = 0.1f))
                                    .border(1.dp, palette.neonAccent.copy(alpha = 0.4f), CircleShape)
                            ) {
                                Icon(Icons.Default.Add, null, tint = palette.neonAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // GENRES HUD (Smart Playlists)
                        item {
                            Text(
                                text = "CORE_FILTERS // GENRE_MATRICES",
                                color = palette.secondaryAccent.copy(alpha = 0.8f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        
                        items(uiState.distinctGenres) { genre ->
                            PlaylistModuleItem(
                                name = genre,
                                type = "CORE",
                                onClick = { onGenreSelected(genre) },
                                palette = palette
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "USER_VOLUMES // SEQUENCE_ARCHIVE",
                                color = palette.secondaryAccent.copy(alpha = 0.8f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }

                        items(uiState.playlistsList) { playlist ->
                            PlaylistModuleItem(
                                name = playlist.name,
                                type = "USER",
                                onClick = { onPlaylistSelected(playlist.id) },
                                onLongClick = { showRenameDialog = playlist.id },
                                onDeleteClick = { showDeletePlaylistDialog = playlist.id },
                                palette = palette
                            )
                        }
                    }
                }
            } else {
                // --- PLAYLIST DETAIL (Hardware Interface Style) ---
                val activePlaylistName = uiState.playlistsList.find { it.id == uiState.activePlaylistId }?.name ?: uiState.selectedGenre ?: "PLAYLIST"
                var reorderList by remember(uiState.playlistSongs) { mutableStateOf(uiState.playlistSongs) }
                var draggedItemIndex by remember { mutableStateOf<Int?>(null) }
                var dragOffset by remember { mutableStateOf(0f) }

                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    if (isEditMode) {
                        // SELECTION HUD
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.neonAccent.copy(alpha = 0.15f))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onClearSelection) {
                                    Icon(Icons.Default.Close, null, tint = Color.White)
                                }
                                Text(
                                    text = "SELECTED: ${uiState.selectedPlaylistSongIds.size}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Row {
                                TextButton(onClick = onSelectAll) {
                                    Text("SELECT_ALL", color = palette.neonAccent, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                IconButton(onClick = { uiState.activePlaylistId?.let { onRemoveTracksFromPlaylist(it, uiState.selectedPlaylistSongIds.toList()) } }) {
                                    Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.8f))
                                }
                            }
                        }
                    }

                    // TRACK MATRIX
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        state = lazyListState,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item {
                            // LCD HEADER BLOCK
                            AuraFrame(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                borderColor = palette.neonAccent.copy(alpha = 0.5f),
                                borderWidth = 2.dp,
                                backgroundColor = Color.Transparent,
                                padding = 0.dp
                            ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            palette.dominant.copy(alpha = 0.8f),
                                            palette.screenBacklight.copy(alpha = 0.2f),
                                            Color.Black
                                        )
                                    )
                                )
                        ) {
                            // Technical Matrix Background
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                for (i in 0..10) {
                                    val y = (h / 10) * i
                                    drawLine(
                                        color = palette.neonAccent.copy(alpha = 0.1f),
                                        start = Offset(0f, y),
                                        end = Offset(w, y),
                                        strokeWidth = 1f
                                    )
                                }
                            }

                            IconButton(onClick = onBackToPlaylists, modifier = Modifier.padding(8.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                            }
                            
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black)
                                        .border(2.dp, palette.neonAccent, RoundedCornerShape(4.dp))
                                ) {
                                    if (uiState.playlistCoverUri != null) {
                                        AsyncImage(
                                            model = uiState.playlistCoverUri,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            Icons.AutoMirrored.Filled.PlaylistPlay,
                                            null,
                                            tint = palette.neonAccent.copy(alpha = 0.4f),
                                            modifier = Modifier.fillMaxSize().padding(16.dp)
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Text(
                                    text = activePlaylistName.uppercase(),
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 4.sp
                                )
                                Text(
                                    text = "FS_KERNEL_OBJECT // SEQUENCE_MAP: ${uiState.playlistSongs.size}",
                                    color = palette.neonAccent,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "SECTORS_VERIFIED // IO_STREAMS: READY",
                                    color = palette.secondaryAccent.copy(alpha = 0.6f),
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        } // Closes AuraFrame
                        } // Closes item

                        itemsIndexed(reorderList, { _, s -> s.id }) { index, song ->
                            val sel = uiState.selectedPlaylistSongIds.contains(song.id.toLong())
                            val bg by animateColorAsState(
                                if (draggedItemIndex == index) Color.White.copy(alpha = 0.1f)
                                else if (sel) palette.neonAccent.copy(alpha = 0.1f)
                                else Color.Transparent,
                                label = ""
                            )
                            
                            AuraFrame(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) {
                                        if (!isEditMode && uiState.activePlaylistId != null) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { draggedItemIndex = index },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffset += dragAmount.y
                                                    if (dragOffset > 50f && index < reorderList.size - 1) {
                                                        val m = reorderList.toMutableList()
                                                        val item = m.removeAt(index)
                                                        m.add(index + 1, item)
                                                        reorderList = m
                                                        draggedItemIndex = index + 1
                                                        dragOffset = 0f
                                                    } else if (dragOffset < -50f && index > 0) {
                                                        val m = reorderList.toMutableList()
                                                        val item = m.removeAt(index)
                                                        m.add(index - 1, item)
                                                        reorderList = m
                                                        draggedItemIndex = index - 1
                                                        dragOffset = 0f
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggedItemIndex = null
                                                    dragOffset = 0f
                                                    uiState.activePlaylistId?.let { onUpdatePlaylistOrder(it, reorderList.map { it.id.toLong() }) }
                                                }
                                            )
                                        }
                                    }
                                    .combinedClickable(
                                        onClick = { if (isEditMode) onToggleSelection(song.id.toLong()) else onPlayTrack(song) },
                                        onLongClick = { onToggleSelection(song.id.toLong()) }
                                    ),
                                borderColor = if (uiState.currentTrack.id == song.id) palette.neonAccent.copy(alpha = 0.5f) else Color.DarkGray.copy(alpha = 0.1f),
                                borderWidth = 1.dp,
                                backgroundColor = bg,
                                padding = 8.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Matrix Index
                                    Text(
                                        text = String.format("%02d", index + 1),
                                        color = if (uiState.currentTrack.id == song.id) palette.neonAccent else Color.DarkGray,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.width(20.dp)
                                    )

                                    // Album Art Thumb
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color.Black)
                                            .border(1.dp, if (uiState.currentTrack.id == song.id) palette.neonAccent else palette.neonAccent.copy(alpha = 0.2f), RoundedCornerShape(2.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val artUri = remember(song.albumId) {
                                            if (song.albumId != null) {
                                                ContentUris.withAppendedId(
                                                    Uri.parse("content://media/external/audio/albumart"),
                                                    song.albumId
                                                )
                                            } else null
                                        }
                                        
                                        AsyncImage(
                                            model = artUri,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                            error = painterResource(android.R.drawable.ic_menu_report_image),
                                            placeholder = painterResource(android.R.drawable.ic_menu_report_image)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title.uppercase(),
                                            color = if (uiState.currentTrack.id == song.id) palette.neonAccent else Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "ARTIST: ${song.artist.uppercase()} // CODEC: ${song.codec}",
                                            color = Color.White.copy(alpha = 0.4f),
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Text(
                                        text = song.durationFormatted,
                                        color = if (uiState.currentTrack.id == song.id) palette.neonAccent else Color.Gray,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )

                                    var sm by remember { mutableStateOf(false) }
                                    Box {
                                        IconButton(onClick = { sm = true }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.MoreVert, null, tint = Color.White.copy(alpha = 0.3f))
                                        }
                                        DropdownMenu(sm, { sm = false }, modifier = Modifier.background(Color(0xFF0F0F13))) {
                                            DropdownMenuItem(
                                                text = { Text("PLAY_NEXT", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                                onClick = { sm = false; onPlayNext(song) }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("ADD_TO_QUEUE", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                                onClick = { sm = false; onAddToQueue(song) }
                                            )
                                            if (uiState.activePlaylistId != null) {
                                                DropdownMenuItem(
                                                    text = { Text("REMOVE", color = Color.Red, fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                                    onClick = { sm = false; onRemoveTrackFromPlaylist(uiState.activePlaylistId, song.id.toLong()) }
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
    }

    // --- DIALOGS (Y2K Hardware Look) ---

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("INIT_NEW_SEQUENCE", fontFamily = FontFamily.Monospace, fontSize = 14.sp) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Identifier", fontSize = 11.sp) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = { if (name.isNotBlank()) { onCreatePlaylist(name.trim()); showCreateDialog = false } }) {
                    Text("CREATE", color = palette.neonAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("CANCEL") }
            },
            containerColor = Color(0xFF12121A),
            titleContentColor = palette.neonAccent,
            textContentColor = Color.White
        )
    }

    if (showRenameDialog != null) {
        val id = showRenameDialog!!
        var name by remember { mutableStateOf(uiState.playlistsList.find { it.id == id }?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text("RENAME_SEQUENCE", fontFamily = FontFamily.Monospace, fontSize = 14.sp) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("New Identifier", fontSize = 11.sp) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = { if (name.isNotBlank()) { onRenamePlaylist(id, name.trim()); showRenameDialog = null } }) {
                    Text("RENAME", color = palette.neonAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = null }) { Text("CANCEL") }
            },
            containerColor = Color(0xFF12121A),
            titleContentColor = palette.neonAccent,
            textContentColor = Color.White
        )
    }

    if (showDeletePlaylistDialog != null) {
        val id = showDeletePlaylistDialog!!
        AlertDialog(
            onDismissRequest = { showDeletePlaylistDialog = null },
            title = { Text("DELETE_SEQUENCE", fontFamily = FontFamily.Monospace, fontSize = 14.sp) },
            text = { Text("PERMANENT_REMOVAL: ARE YOU SURE?", fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
            confirmButton = {
                TextButton(onClick = { onDeletePlaylist(id); showDeletePlaylistDialog = null }) {
                    Text("DELETE", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePlaylistDialog = null }) { Text("CANCEL") }
            },
            containerColor = Color(0xFF12121A),
            titleContentColor = Color.Red,
            textContentColor = Color.White
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistModuleItem(
    name: String,
    type: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    palette: AuraPalette
) {
    AuraFrame(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        borderColor = palette.neonAccent.copy(alpha = 0.2f),
        borderWidth = 1.dp,
        padding = 0.dp // Custom padding for inner layout
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            palette.neonAccent.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black)
                    .border(1.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (type == "CORE") Icons.Default.AutoFixHigh else Icons.Default.QueueMusic,
                    null,
                    tint = palette.neonAccent,
                    modifier = Modifier.size(24.dp)
                )
                
                // Scanner Line effect
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.neonAccent.copy(alpha = 0.3f))
                        .align(Alignment.Center)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name.uppercase(),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "MOUNTED // FS_OBJECT: $type",
                    color = palette.secondaryAccent.copy(alpha = 0.7f),
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            if (onDeleteClick != null) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.Close, 
                        null, 
                        tint = Color.Red.copy(alpha = 0.6f), 
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Icon(
                    Icons.Default.PlayArrow,
                    null,
                    tint = palette.neonAccent.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
