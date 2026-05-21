package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val CelestialDarkColorScheme = darkColorScheme(
    primary = StarBlue,
    secondary = StarCyan,
    tertiary = StarGold,
    background = SpaceObsidian,
    surface = SpaceAbyss,
    onPrimary = SpaceObsidian,
    onSecondary = SpaceObsidian,
    onBackground = Color.White,
    onSurface = Color.White
)

private val DarkColorScheme =
  darkColorScheme(primary = Purple80, secondary = PurpleGrey80, tertiary = Pink80)

private val LightColorScheme =
  lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = false, // Set to false to preserve strict astrophysical branding
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      darkTheme -> CelestialDarkColorScheme
      else -> CelestialDarkColorScheme // Force dark space background by default for main UI
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
