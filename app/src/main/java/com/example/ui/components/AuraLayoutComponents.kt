package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAuraColors
import com.example.util.AuraPalette
import com.example.viewmodel.AuraTab

@Composable
fun AuraFaciaHeader(palette: AuraPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Color.Black)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "AURA // HIGH-FIDELITY",
                color = palette.neonAccent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
            Text(
                text = "DIGITAL AUDIO CONTROL SYSTEM",
                color = palette.screenBacklight.copy(alpha = 0.6f),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "System Config",
            tint = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun AuraModuleTabsRow(
    currentTab: AuraTab,
    onTabSelected: (AuraTab) -> Unit,
    palette: AuraPalette
) {
    // Moved to MainActivity's NavigationBar for system compliance, 
    // but kept here for backward compatibility if needed.
}

@Composable
fun MiniScrewHole(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(color, Color.Black)
                )
            )
            .border(0.5.dp, Color.DarkGray, CircleShape)
    )
}

@Composable
fun AccessoryToggle(
    label: String,
    status: String,
    isActive: Boolean,
    onClick: () -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier,
    tag: String = ""
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (isActive) palette.neonAccent.copy(alpha = 0.15f) else Color.Transparent)
            .border(1.dp, if (isActive) palette.neonAccent.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (isActive) palette.neonAccent else Color.White.copy(alpha = 0.4f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = status.uppercase(),
            color = if (isActive) Color.White else Color.White.copy(alpha = 0.2f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
fun AuraFrame(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    backgroundColor: Color? = null,
    padding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAuraColors.current
    val finalBorderColor = borderColor ?: palette.screenBacklight.copy(alpha = 0.3f)
    val backgroundBrush = if (backgroundColor != null) {
        Brush.verticalGradient(
            colors = listOf(
                backgroundColor.copy(alpha = 0.85f),
                backgroundColor
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.chassisStart, palette.chassisEnd)
        )
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(backgroundBrush)
            .border(borderWidth, finalBorderColor, RoundedCornerShape(4.dp))
            .padding(padding)
    ) {
        content()
    }
}

// Extension to darken a color slightly for borders
private fun Color.coerceDark(): Color {
    return this.copy(red = this.red * 0.7f, green = this.green * 0.7f, blue = this.blue * 0.7f)
}

@Composable
fun AuraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color.White
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(Color.Black)
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
