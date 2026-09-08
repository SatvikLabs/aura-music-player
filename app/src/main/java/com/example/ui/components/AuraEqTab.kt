package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState

@Composable
fun AuraEqTab(
    uiState: PlayerUiState,
    onPresetSelected: (String) -> Unit,
    onSliderChanged: (Int, Float) -> Unit,
    onAutoEqQueryChanged: (String) -> Unit,
    onApplyAutoEq: (String) -> Unit,
    onSaveCustomPreset: (String, List<Float>) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onLoadCustomPreset: (com.example.data.CustomEqPreset) -> Unit,
    palette: AuraPalette
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Multi-band rack equalizer component
        EqualizerDeck(
            eqEnabled = uiState.eqEnabled,
            selectedPreset = uiState.activeEqProfile, // Updated from selectedEqPreset
            eqSliders = uiState.eqSliders,
            onPresetSelected = onPresetSelected,
            onSliderChanged = onSliderChanged,
            customPresetsList = uiState.customPresetsList,
            onSaveCustomPreset = onSaveCustomPreset,
            onDeleteCustomPreset = onDeleteCustomPreset,
            onLoadCustomPreset = onLoadCustomPreset,
            palette = palette
        )

        // AUTO-EQ PROFILE DIRECT TARGET SEARCH COUPLER
        AuraFrame(
            modifier = Modifier.fillMaxWidth(),
            borderColor = palette.secondaryAccent.copy(alpha = 0.4f),
            borderWidth = 1.5.dp,
            padding = 12.dp
        ) {
            Text(
                text = "AUTOEQ TARGET PROFILE INTEGRATION",
                color = palette.secondaryAccent,
                fontSize = 11.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Match direct compensation curves for standard reference IEM models",
                color = Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Search query bar field
            OutlinedTextField(
                value = uiState.autoEqProfileQuery,
                onValueChange = onAutoEqQueryChanged,
                modifier = Modifier.fillMaxWidth().testTag("auto_eq_input"),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                placeholder = { Text("Search e.g. Sennheiser, Moondrop...", color = Color.DarkGray, fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonAccent,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedContainerColor = Color.Black,
                    unfocusedContainerColor = Color.Black
                ),
                maxLines = 1,
                trailingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "search", tint = palette.neonAccent) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Filter targets list matching search query
            val rawProfiles = listOf(
                "Sennheiser HD600 Reference Slate",
                "Moondrop Aria IEM Target",
                "Sony IER-M9 Stage Flat",
                "KZ ZSN Pro Bright Acoustic",
                "Generic Harman In-Ear Curve 2021"
            )
            val filteredProfiles = rawProfiles.filter {
                it.contains(uiState.autoEqProfileQuery, ignoreCase = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                filteredProfiles.forEach { profile ->
                    val isCurrent = uiState.selectedHeadphoneProfile == profile

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isCurrent) palette.neonAccent else Color.Black)
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.2f))
                            .clickable {
                                onApplyAutoEq(profile)
                                Toast.makeText(context, "$profile loaded into Hardware Phase Modulators", Toast.LENGTH_SHORT).show()
                            }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile,
                            color = if (isCurrent) Color.Black else Color.White,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        if (isCurrent) {
                            Text(
                                text = "ACTIVE COMP",
                                color = Color.Black,
                                fontSize = 8.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}
