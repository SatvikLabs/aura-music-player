package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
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
import com.example.data.RepeatMode
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MiniPlayer(
    uiState: PlayerUiState,
    onPlayPauseToggle: () -> Unit,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    onClick: () -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val track = uiState.currentTrack

    var model by remember(track) { mutableStateOf<Any?>(null) }
    LaunchedEffect(track) {
        withContext(Dispatchers.IO) {
            val cacheFile = java.io.File(context.cacheDir, "album_art_${track.id}.jpg")
            model = if (cacheFile.exists()) {
                cacheFile
            } else {
                track.albumId?.let { albId ->
                    android.content.ContentUris.withAppendedId(
                        android.net.Uri.parse("content://media/external/audio/albumart"),
                        albId
                    ).toString()
                }
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0F0F13))
            .border(1.5.dp, palette.neonAccent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Album Art Thumbnail
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = "Mini Art",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(0.5.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(3.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black)
                        .border(0.5.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = "No Art",
                        tint = palette.secondaryAccent.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Title + Artist Column with scrolling marquee effect
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = track.title.uppercase(),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Text(
                    text = "${track.artist.uppercase()} // ${track.sampleRate}",
                    color = palette.neonAccent.copy(alpha = 0.8f),
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Playback Buttons Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp) // No extra spacing needed since target is 48.dp
        ) {
            // Prev button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onPrevClick() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.neonAccent.copy(alpha = 0.1f))
                        .border(1.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = palette.neonAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Play/Pause Action Button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onPlayPauseToggle() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (uiState.isPlaying) Color(0xFFD32F2F) else palette.neonAccent)
                        .border(1.5.dp, if (uiState.isPlaying) Color(0xFFD32F2F) else palette.neonAccent, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause Toggle",
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Next button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onNextClick() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.neonAccent.copy(alpha = 0.1f))
                        .border(1.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Track",
                        tint = palette.neonAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
