package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AuraPalette

@Composable
fun AlphabetScroller(
    availableLetters: Set<Char>,
    onLetterSelected: (Char) -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val alphabet = remember { ('A'..'Z').toList() + '#' }
    var height by remember { mutableStateOf(0f) }

    fun selectLetterAtY(y: Float) {
        if (height <= 0f) return
        val normalizedY = y / height
        val index = (normalizedY * alphabet.size).toInt().coerceIn(0, alphabet.size - 1)
        val letter = alphabet[index]
        if (availableLetters.contains(letter)) {
            onLetterSelected(letter)
        }
    }

    Box(
        modifier = modifier
            .width(22.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black)
            .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .onGloballyPositioned { coordinates ->
                height = coordinates.size.height.toFloat()
            }
            .pointerInput(alphabet, height) {
                detectTapGestures(
                    onPress = { offset ->
                        selectLetterAtY(offset.y)
                    }
                )
            }
            .pointerInput(alphabet, height) {
                detectDragGestures(
                    onDragStart = { offset ->
                        selectLetterAtY(offset.y)
                    },
                    onDrag = { change, _ ->
                        selectLetterAtY(change.position.y)
                    }
                )
            }
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            alphabet.forEach { letter ->
                val isAvailable = availableLetters.contains(letter)
                Text(
                    text = if (isAvailable) letter.toString() else "·",
                    color = if (isAvailable) palette.neonAccent else Color.Gray.copy(alpha = 0.2f),
                    fontSize = 9.sp,
                    fontWeight = if (isAvailable) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
