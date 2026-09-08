package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState

/**
 * AUTHORITATIVE QUEUE MANAGER HUD.
 */
@Composable
fun QueueScreen(
    onDismiss: () -> Unit,
    uiState: PlayerUiState,
    onRemoveFromQueue: (Int) -> Unit,
    onReorderQueue: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    palette: AuraPalette
) {
    val lazyListState = rememberLazyListState()

    // Overlay style dialog using AuraFrame
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        AuraFrame(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.7f)
                .clickable(enabled = false) { },
            borderColor = palette.neonAccent.copy(alpha = 0.5f),
            borderWidth = 2.dp,
            padding = 16.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AURA // QUEUE_BUFFER",
                        color = palette.neonAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    
                    AuraButton(
                        text = "FLUSH",
                        onClick = onClearQueue,
                        color = Color.Red.copy(alpha = 0.8f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // UP NEXT
                    if (uiState.queueList.isNotEmpty()) {
                        item {
                            Text(
                                text = "PRIORITY_SEQUENCE [UP_NEXT]",
                                color = palette.secondaryAccent,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        
                        itemsIndexed(uiState.queueList) { idx, track ->
                            QueueItem(
                                index = idx + 1,
                                track = track,
                                isBacklog = false,
                                onRemove = { onRemoveFromQueue(track.id) },
                                onMoveUp = { if (idx > 0) onReorderQueue(idx, idx - 1) },
                                onMoveDown = { if (idx < uiState.queueList.size - 1) onReorderQueue(idx, idx + 1) },
                                palette = palette
                            )
                        }
                    }

                    // BACKLOG
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "CONTEXT_BACKLOG [AUTO_GEN]",
                            color = Color.Gray,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    itemsIndexed(uiState.backlogList) { idx, track ->
                        val isCurrent = uiState.currentTrack.id == track.id
                        QueueItem(
                            index = idx + 1,
                            track = track,
                            isBacklog = true,
                            isCurrent = isCurrent,
                            onRemove = null,
                            onMoveUp = null,
                            onMoveDown = null,
                            palette = palette
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                
                AuraButton(
                    text = "DISMISS_HUD",
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                    color = palette.neonAccent
                )
            }
        }
    }
}

@Composable
fun QueueItem(
    index: Int,
    track: com.example.data.Track,
    isBacklog: Boolean,
    isCurrent: Boolean = false,
    onRemove: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    palette: AuraPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(if (isCurrent) palette.neonAccent.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.4f))
            .border(0.5.dp, if (isCurrent) palette.neonAccent.copy(alpha = 0.5f) else Color.DarkGray.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = String.format(java.util.Locale.US, "%02d", index),
            color = if (isCurrent) palette.neonAccent else Color.DarkGray,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title.uppercase(),
                color = if (isCurrent) palette.neonAccent else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = track.artist.uppercase(),
                color = Color.Gray,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }

        if (!isBacklog) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { onMoveUp?.invoke() }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.KeyboardArrowUp, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { onMoveDown?.invoke() }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.KeyboardArrowDown, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { onRemove?.invoke() }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
