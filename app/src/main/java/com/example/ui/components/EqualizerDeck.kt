package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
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
    val presets = listOf("FLAC NEUTRAL", "Flat", "KZ Castor (Harman Target)", "IEM BOOST", "TUBE WARMTH", "BASS MONSTER", "VOCAL PRESENCE")
    val bands = listOf("PRE", "60", "170", "310", "600", "1K", "3K", "6K", "12K", "14K", "16K")
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetSaveName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0F0F13))
            .border(2.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(10.dp)
            .testTag("equalizer_deck")
    ) {
        // Equalizer Header Block
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "AURA EQUALIZER",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                // Active indicator dot
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (eqEnabled) palette.neonAccent else Color.Red)
                )
            }

            Text(
                text = "${if (eqEnabled) "STATE: ON" else "STATE: BYPASS"} // DB-RANGE +12/-12",
                color = palette.neonAccent.copy(alpha = 0.8f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Preset Chips selection
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            presets.forEach { preset ->
                val isActive = selectedPreset == preset && eqEnabled
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isActive) palette.neonAccent else Color(0xFF1D1B22))
                        .border(
                            1.dp,
                            if (isActive) palette.neonAccent else Color.DarkGray,
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { onPresetSelected(preset) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("preset_chip_$preset")
                ) {
                    Text(
                        text = preset,
                        color = if (isActive) Color.Black else Color.White,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Custom DB presets in the flow!
            customPresetsList.forEach { cp ->
                val isActive = selectedPreset == cp.name && eqEnabled
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isActive) palette.secondaryAccent else Color(0xFF1D1B22))
                        .border(
                            1.dp,
                            if (isActive) palette.secondaryAccent else Color.DarkGray,
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { onLoadCustomPreset(cp) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("custom_preset_chip_${cp.name}"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cp.name.uppercase(),
                        color = if (isActive) Color.Black else Color.White,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete preset",
                        tint = if (isActive) Color.Black.copy(alpha = 0.6f) else Color.Red.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(12.dp)
                            .clickable { onDeleteCustomPreset(cp.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Save preset controller
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "SAVED INTERPOLATION SLOTS",
                color = palette.secondaryAccent,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "SAVE AS CUSTOM",
                color = palette.neonAccent,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .border(0.5.dp, palette.neonAccent.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                    .clickable { showSaveDialog = true }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("btn_save_presets")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Mini Frequency curve visualization line at the top of bands, like Winamp skins!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(Color.Black, RoundedCornerShape(2.dp))
                .border(1.dp, palette.neonAccent.copy(alpha = 0.15f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Central bypass flat line in gray
                drawLine(
                    color = Color.Gray.copy(alpha = 0.2f),
                    start = Offset(0f, h / 2f),
                    end = Offset(w, h / 2f),
                    strokeWidth = 1f
                )

                // Render dynamic spline connecting the EQ sliders
                if (eqEnabled) {
                    // Render subtle dashed Target Curve (Harman Target) (Issue 4B)
                    val targetGains = listOf(0f, 6.5f, 2.5f, 0f, -1f, 1f, 7.5f, 3.5f, 4f, 2f, 1f)
                    val targetPath = Path()
                    val segmentWidth = w / 10f
                    for (i in 0..10) {
                        val slValue = targetGains[i]
                        val scaledY = (h / 2f) - (slValue / 12f) * (h / 2.5f)
                        val x = i * segmentWidth
                        if (i == 0) {
                            targetPath.moveTo(x, scaledY)
                        } else {
                            targetPath.lineTo(x, scaledY)
                        }
                    }
                    drawPath(
                        path = targetPath,
                        color = palette.secondaryAccent.copy(alpha = 0.4f),
                        style = Stroke(
                            width = 1f,
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                        )
                    )

                    val path = Path()
                    for (i in 0..10) {
                        val slValue = eqSliders[i] // ranges -12f to 12f
                        // Project slValue into coordinate y space (height center at 0)
                        val scaledY = (h / 2f) - (slValue / 12f) * (h / 2.5f)
                        val x = i * segmentWidth

                        if (i == 0) {
                            path.moveTo(x, scaledY)
                        } else {
                            path.lineTo(x, scaledY)
                        }
                    }

                    drawPath(
                        path = path,
                        color = palette.neonAccent,
                        style = Stroke(width = 2.5f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 11 Physical Slider Bars Layout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 0..10) {
                val bandLabel = bands[i]
                val sliderVal = eqSliders[i]

                Column(
                    modifier = Modifier.width(36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Slider Band Legend frequency label
                    Text(
                        text = bandLabel,
                        color = if (i == 0) palette.secondaryAccent else palette.neonAccent.copy(alpha = 0.9f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Physical Vertical Slider Column
                    Box(
                        modifier = Modifier
                            .height(100.dp)
                            .width(18.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Black)
                            .border(1.dp, Color.DarkGray.copy(alpha = 0.5f))
                            .pointerInput(eqEnabled) {
                                if (!eqEnabled) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val norm = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                                        onSliderChanged(i, norm * 24f - 12f)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val norm = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                                        onSliderChanged(i, norm * 24f - 12f)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Slider active filling track
                        val progressNorm = (sliderVal + 12f) / 24f // range 0.0 to 1.0
                        
                        // Centered vertical alignment line
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val trackW = size.width
                            val trackH = size.height

                            // Draw slot track
                            drawLine(
                                color = Color.DarkGray,
                                start = Offset(trackW / 2f, 0f),
                                end = Offset(trackW / 2f, trackH),
                                strokeWidth = 2.5f
                            )

                            // Centered tick mark at 0dB limit
                            drawLine(
                                color = palette.secondaryAccent.copy(alpha = 0.4f),
                                start = Offset(0f, trackH / 2f),
                                end = Offset(trackW, trackH / 2f),
                                strokeWidth = 1.5f
                            )

                            // Physical glowing thumb block drawn directly
                            val thumbHeight = 12f
                            val thumbY = (trackH - thumbHeight) * (1f - progressNorm)

                            // Slider metallic knob color changes to red if slider is bypassed/maxed
                            val knobColor = if (eqEnabled) palette.neonAccent else Color.DarkGray

                            // Track fill line up to knob
                            drawLine(
                                color = palette.secondaryAccent.copy(alpha = if (eqEnabled) 0.6f else 0.2f),
                                start = Offset(trackW / 2f, trackH),
                                end = Offset(trackW / 2f, thumbY + (thumbHeight / 2f)),
                                strokeWidth = 3f
                            )

                            drawRect(
                                color = knobColor,
                                topLeft = Offset(1.5f, thumbY),
                                size = Size(trackW - 3f, thumbHeight)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Individual Value reading eg '+3dB'
                    Text(
                        text = String.format("%+1.0f", sliderVal),
                        color = if (eqEnabled) Color.White else Color.DarkGray,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    // SAVE INTERPOLATOR DIALOG
    if (showSaveDialog) {
        XPDialog(
            title = "SAVE SIGNAL INTERPOLATOR",
            onDismissRequest = { showSaveDialog = false },
            confirmButton = {
                XPButton(
                    text = "MOUNT",
                    onClick = {
                        if (presetSaveName.isNotBlank()) {
                            onSaveCustomPreset(presetSaveName, eqSliders)
                            presetSaveName = ""
                            showSaveDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_preset_btn"),
                    enabled = presetSaveName.isNotBlank()
                )
            },
            dismissButton = {
                XPButton(text = "ABORT", onClick = { showSaveDialog = false })
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Tag current slider registers directly to memory block:",
                    color = Color.Black.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = presetSaveName,
                    onValueChange = { presetSaveName = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("eq_preset_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF0054E3),
                        unfocusedBorderColor = Color(0xFF808080),
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color.Black),
                    placeholder = { Text("SLOT_LABEL", fontSize = 11.sp, color = Color.Gray.copy(alpha = 0.6f)) },
                    singleLine = true
                )
            }
        }
    }
}
