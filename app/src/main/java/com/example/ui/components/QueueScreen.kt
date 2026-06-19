package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AuraPalette
import com.example.viewmodel.AuraPlayerViewModel

@Composable
fun QueueScreen(
    onDismiss: () -> Unit,
    viewModel: AuraPlayerViewModel,
    palette: AuraPalette
) {
    val queueList by viewModel.queue.collectAsState()
    val lazyListState = rememberLazyListState()

    XPDialog(
        title = "AURA CORE PLAYBACK QUEUE MANAGER",
        onDismissRequest = onDismiss,
        dismissButton = {
            XPButton(text = "CLOSE", onClick = onDismiss)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL QUEUED SECTORS: ${queueList.size}",
                    color = Color.Black.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                if (queueList.isNotEmpty()) {
                    XPButton(
                        text = "CLEAR ALL",
                        onClick = { viewModel.clearQueue() }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(Color.White)
                    .border(1.dp, Color(0xFF003C74)) // Windows XP Luna blue input border
                    .padding(4.dp)
            ) {
                if (queueList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "QUEUE BUFFER EMPTY\nAdd tracks via song context menus",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = lazyListState,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(queueList) { idx, track ->
                            var draggedOffset by remember { mutableStateOf(0f) }
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF1EFE2))
                                    .border(0.5.dp, Color.LightGray)
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .offset(y = draggedOffset.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(0.6f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Drag Handle (Long-press to drag reorder support)
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Drag Handle",
                                        tint = Color.Gray,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .pointerInput(idx) {
                                                detectDragGesturesAfterLongPress(
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        draggedOffset += dragAmount.y / density
                                                        
                                                        // Swap thresholds (item height roughly 48dp)
                                                        if (draggedOffset > 40f && idx < queueList.size - 1) {
                                                            viewModel.reorderQueue(idx, idx + 1)
                                                            draggedOffset = 0f
                                                        } else if (draggedOffset < -40f && idx > 0) {
                                                            viewModel.reorderQueue(idx, idx - 1)
                                                            draggedOffset = 0f
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        draggedOffset = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggedOffset = 0f
                                                    }
                                                )
                                            }
                                    )

                                    Column {
                                        Text(
                                            text = "${idx + 1}. ${track.title}",
                                            color = Color.Black,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = track.artist,
                                            color = Color.Gray,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Move Up Button
                                    IconButton(
                                        onClick = {
                                            if (idx > 0) viewModel.reorderQueue(idx, idx - 1)
                                        },
                                        modifier = Modifier.size(24.dp),
                                        enabled = idx > 0
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = "Move Up",
                                            tint = if (idx > 0) Color.DarkGray else Color.LightGray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // Move Down Button
                                    IconButton(
                                        onClick = {
                                            if (idx < queueList.size - 1) viewModel.reorderQueue(idx, idx + 1)
                                        },
                                        modifier = Modifier.size(24.dp),
                                        enabled = idx < queueList.size - 1
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Move Down",
                                            tint = if (idx < queueList.size - 1) Color.DarkGray else Color.LightGray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // Remove from queue
                                    IconButton(
                                        onClick = { viewModel.removeFromQueue(track.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove",
                                            tint = Color.Red,
                                            modifier = Modifier.size(14.dp)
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
