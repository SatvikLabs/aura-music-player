package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AuraPalette

@Composable
fun EqualizerDeck(
    eqEnabled: Boolean,
    selectedPreset: String,
    eqSliders: List<Float>, // 0 = Preamplifier, 1-10 = freq bands
    onPresetSelected: (String) -> Unit,
    onSliderChanged: (Int, Float) -> Unit,
    customPresetsList: List<com.example.data.CustomEqPreset>,
    onSaveCustomPreset: (String, List<Float>) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onLoadCustomPreset: (com.example.data.CustomEqPreset) -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var showSaveDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // HEADER: MODE STATUS (PSP/Hardware style)
        AuraFrame(
            modifier = Modifier.fillMaxWidth(),
            borderColor = palette.neonAccent.copy(alpha = 0.5f),
            borderWidth = 1.5.dp,
            padding = 10.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AURA CORE // DSP ENGINE",
                        color = palette.neonAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (eqEnabled) "HARDWARE BYPASS: INACTIVE" else "HARDWARE BYPASS: ACTIVE",
                        color = if (eqEnabled) Color.Green.copy(alpha = 0.7f) else Color.Red.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // MODE INDICATOR (Hardware Look)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.neonAccent.copy(alpha = 0.15f))
                        .border(1.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "PROFILE: $selectedPreset".uppercase(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // GRAPH VISUALIZATION
        AuraFrame(
            modifier = Modifier.fillMaxWidth(),
            borderColor = palette.neonAccent.copy(alpha = 0.2f),
            backgroundColor = Color.Black,
            padding = 0.dp
        ) {
            EqualizerGraph(eqSliders, palette)
        }

        // SLIDERS DECK
        AuraFrame(
            modifier = Modifier.fillMaxWidth(),
            borderColor = Color.DarkGray.copy(alpha = 0.3f),
            padding = 12.dp
        ) {
            Text(
                text = "FREQUENCY RESPONSE CALIBRATION",
                color = Color.Gray,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Freq bands readout
            val bands = listOf("31", "62", "125", "250", "500", "1K", "2K", "4K", "8K", "16K")
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Preamplifier slider (index 0)
                EqVerticalSlider(
                    label = "PRE",
                    value = eqSliders.getOrElse(0) { 0f },
                    onValueChange = { onSliderChanged(0, it) },
                    palette = palette,
                    isPre = true
                )

                // Band sliders (index 1-10)
                bands.forEachIndexed { index, band ->
                    EqVerticalSlider(
                        label = band,
                        value = eqSliders.getOrElse(index + 1) { 0f },
                        onValueChange = { onSliderChanged(index + 1, it) },
                        palette = palette
                    )
                }
            }
        }

        // PRESETS SELECTOR
        Text(
            text = "SYSTEM TARGET PROFILES",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        val factoryPresets = listOf("Neutral", "Studio", "Warm", "Bass Boost", "Rock", "Metal", "Hip-Hop", "Jazz", "Pop", "Electronic")
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(factoryPresets) { preset ->
                PresetChip(
                    name = preset,
                    isSelected = selectedPreset == preset,
                    onClick = { onPresetSelected(preset) },
                    palette = palette
                )
            }
        }

        // CUSTOM PRESETS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "USER DEFINED CALIBRATIONS",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            IconButton(onClick = { showSaveDialog = true }) {
                Icon(Icons.Default.Add, null, tint = palette.neonAccent, modifier = Modifier.size(18.dp))
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(customPresetsList) { preset ->
                Box(contentAlignment = Alignment.TopEnd) {
                    PresetChip(
                        name = preset.name,
                        isSelected = selectedPreset == preset.name,
                        onClick = { onLoadCustomPreset(preset) },
                        palette = palette
                    )
                    Icon(
                        Icons.Default.Delete,
                        null,
                        tint = Color.Red.copy(alpha = 0.5f),
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onDeleteCustomPreset(preset.id) }
                            .offset(x = 4.dp, y = (-4).dp)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(80.dp))
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("SAVE CALIBRATION", fontFamily = FontFamily.Monospace, fontSize = 14.sp) },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    label = { Text("Preset Name", fontSize = 12.sp) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPresetName.isNotBlank()) {
                        onSaveCustomPreset(newPresetName, eqSliders)
                        newPresetName = ""
                        showSaveDialog = false
                    }
                }) { Text("SAVE", color = palette.neonAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("CANCEL") }
            },
            containerColor = Color(0xFF12121A),
            textContentColor = Color.White,
            titleContentColor = palette.neonAccent
        )
    }
}

@Composable
fun EqualizerGraph(
    eqSliders: List<Float>,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxWidth().height(100.dp)) {
        val width = size.width
        val height = size.height
        val midY = height / 2
        
        // Background grid
        val gridLines = 5
        for (i in 0..gridLines) {
            val y = (height / gridLines) * i
            drawLine(
                color = Color.DarkGray.copy(alpha = 0.2f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1f
            )
        }

        val points = if (eqSliders.size > 1) eqSliders.drop(1) else List(10) { 0f }
        val stepX = width / (points.size - 1).coerceAtLeast(1)
        val path = Path()
        
        points.forEachIndexed { index, value ->
            val x = index * stepX
            val y = midY - (value / 15f) * (height / 2f) // Range +/- 15dB
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                // Bezier for smoothness
                val prevX = (index - 1) * stepX
                val prevValue = points[index - 1]
                val prevY = midY - (prevValue / 15f) * (height / 2f)
                path.cubicTo(
                    prevX + stepX / 2f, prevY,
                    x - stepX / 2f, y,
                    x, y
                )
            }
        }
        
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                listOf(palette.eqGradientTop, palette.eqGradientBottom)
            ),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        
        // Draw 0dB line (Reference)
        drawLine(
            color = palette.neonAccent.copy(alpha = 0.3f),
            start = Offset(0f, midY),
            end = Offset(width, midY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )
    }
}

@Composable
fun EqVerticalSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    palette: AuraPalette,
    isPre: Boolean = false
) {
    var sliderHeight by remember { mutableIntStateOf(0) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(28.dp).fillMaxHeight()
    ) {
        Text(
            text = label,
            color = if (isPre) palette.secondaryAccent else Color.White.copy(alpha = 0.6f),
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // INTERACTIVE SLIDER TRACK
        Box(
            modifier = Modifier
                .weight(1f)
                .width(12.dp) // Wider touch target
                .clip(RoundedCornerShape(2.dp))
                .background(Color.Black)
                .onGloballyPositioned { sliderHeight = it.size.height }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        if (sliderHeight > 0) {
                            // Calculate value based on touch Y position
                            val y = change.position.y
                            val fraction = 1f - (y / sliderHeight).coerceIn(0f, 1f)
                            val newValue = (fraction * 24f) - 12f // Map 0..1 to -12..+12
                            onValueChange(newValue)
                        }
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            // Level bar (Visual)
            val normalizedValue = (value + 12f) / 24f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(normalizedValue.coerceIn(0.01f, 1f))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.eqGradientTop, palette.eqGradientBottom)
                        )
                    )
            )

            // Notch indicator at 0dB
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.Center)
                    .background(Color.White.copy(alpha = 0.2f))
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = if (value >= 0) "+${value.toInt()}" else "${value.toInt()}",
            color = palette.neonAccent,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun PresetChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    palette: AuraPalette
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (isSelected) palette.neonAccent.copy(alpha = 0.2f) else Color(0xFF0F0F13))
            .border(
                1.dp, 
                if (isSelected) palette.neonAccent else Color.Gray.copy(alpha = 0.3f), 
                RoundedCornerShape(4.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = name.uppercase(),
            color = if (isSelected) palette.neonAccent else Color.Gray,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
