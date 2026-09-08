package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import com.example.util.AuraPalette

val LocalAuraColors = compositionLocalOf<AuraPalette> {
    AuraPalette(
        dominant = Color(0xFFFFD700),      // Neon Yellow-Gold
        neonAccent = Color(0xFFFFD700),    // Dominant Gold
        screenBacklight = Color(0x3300F0FF), // Subtle Cyan HUD
        darkBackground = Color(0xFF000000),  // Deep Black
        secondaryAccent = Color(0xFFFF3B30), // Safety Red
        lcdGlow = Color(0xFF00F0FF),
        lcdText = Color(0xFFFFFFFF),
        eqGradientTop = Color(0xFFFFD700),
        eqGradientBottom = Color(0xFFFF3B30),
        chassisStart = Color(0xFF1E1E1E),
        chassisEnd = Color(0xFF000000)
    )
}

@Composable
fun animateAuraPaletteAsState(targetPalette: AuraPalette): AuraPalette {
    val dominant by animateColorAsState(targetPalette.dominant, tween(600), label = "dom")
    val neonAccent by animateColorAsState(targetPalette.neonAccent, tween(600), label = "neon")
    val screenBacklight by animateColorAsState(targetPalette.screenBacklight, tween(600), label = "backlight")
    val darkBackground by animateColorAsState(targetPalette.darkBackground, tween(600), label = "bg")
    val secondaryAccent by animateColorAsState(targetPalette.secondaryAccent, tween(600), label = "sec")
    
    val lcdGlow by animateColorAsState(targetPalette.lcdGlow, tween(600), label = "lcdGlow")
    val lcdText by animateColorAsState(targetPalette.lcdText, tween(600), label = "lcdText")
    val eqGradientTop by animateColorAsState(targetPalette.eqGradientTop, tween(600), label = "eqTop")
    val eqGradientBottom by animateColorAsState(targetPalette.eqGradientBottom, tween(600), label = "eqBot")
    val chassisStart by animateColorAsState(targetPalette.chassisStart, tween(600), label = "cStart")
    val chassisEnd by animateColorAsState(targetPalette.chassisEnd, tween(600), label = "cEnd")
    
    return AuraPalette(
        dominant, neonAccent, screenBacklight, darkBackground, secondaryAccent,
        lcdGlow, lcdText, eqGradientTop, eqGradientBottom, chassisStart, chassisEnd
    )
}

private val DarkColorScheme =
  darkColorScheme(primary = Purple80, secondary = PurpleGrey80, tertiary = Pink80)

private val LightColorScheme =
  lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
  )

@Composable
fun MyApplicationTheme(
  palette: AuraPalette? = null,
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  val auraPalette = animateAuraPaletteAsState(palette ?: AuraPalette(
      dominant = Color(0xFFFFD700),
      neonAccent = Color(0xFFFFD700),
      screenBacklight = Color(0x3300F0FF),
      darkBackground = Color(0xFF000000),
      secondaryAccent = Color(0xFFFF3B30),
      lcdGlow = Color(0xFF00F0FF),
      lcdText = Color(0xFFFFFFFF),
      eqGradientTop = Color(0xFFFFD700),
      eqGradientBottom = Color(0xFFFF3B30),
      chassisStart = Color(0xFF1E1E1E),
      chassisEnd = Color(0xFF000000)
  ))

  androidx.compose.runtime.CompositionLocalProvider(LocalAuraColors provides auraPalette) {
      MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
  }
}
