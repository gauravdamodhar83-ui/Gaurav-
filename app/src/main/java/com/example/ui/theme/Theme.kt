package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
  primary = ForestTeal,
  onPrimary = Color.White,
  primaryContainer = ForestTealContainer,
  onPrimaryContainer = OnForestTealContainer,
  secondary = SunlitAmber,
  onSecondary = Color.White,
  secondaryContainer = SunlitAmberContainer,
  onSecondaryContainer = OnSunlitAmberContainer,
  tertiary = StatusExcused,
  onTertiary = Color.White,
  tertiaryContainer = StatusExcusedSoft,
  onTertiaryContainer = Color(0xFF143152),
  background = WarmParchment,
  onBackground = InkCharcoal,
  surface = WarmParchment,
  onSurface = InkCharcoal,
  surfaceVariant = WarmCream,
  onSurfaceVariant = InkMuted,
  surfaceContainerLowest = WarmCard,
  surfaceContainerLow = Color(0xFFFCFBF8),
  surfaceContainer = WarmCream,
  surfaceContainerHigh = Color(0xFFEAE4D8),
  surfaceContainerHighest = Color(0xFFE2DBCC),
  outline = WarmOutline,
  outlineVariant = WarmOutlineSoft,
  error = StatusAbsent,
  onError = Color.White,
  errorContainer = StatusAbsentSoft,
  onErrorContainer = Color(0xFF5D110E),
)

private val DarkColors = darkColorScheme(
  primary = ForestTealDarkPrimary,
  onPrimary = Color(0xFF042620),
  primaryContainer = ForestTealDarkContainer,
  onPrimaryContainer = Color(0xFFC2ECE2),
  secondary = Color(0xFFF3B159),
  onSecondary = Color(0xFF3E2200),
  secondaryContainer = Color(0xFF593404),
  onSecondaryContainer = Color(0xFFFBE1BE),
  tertiary = Color(0xFF8AB8EC),
  onTertiary = Color(0xFF0E2B4D),
  tertiaryContainer = Color(0xFF1D4168),
  onTertiaryContainer = Color(0xFFD5E7FA),
  background = DarkCanvas,
  onBackground = DarkInk,
  surface = DarkCanvas,
  onSurface = DarkInk,
  surfaceVariant = DarkSurfaceHigh,
  onSurfaceVariant = DarkInkMuted,
  surfaceContainerLowest = Color(0xFF0B1110),
  surfaceContainerLow = DarkSurface,
  surfaceContainer = DarkSurface,
  surfaceContainerHigh = DarkSurfaceHigh,
  surfaceContainerHighest = Color(0xFF233732),
  outline = DarkOutline,
  outlineVariant = Color(0xFF20302C),
  error = Color(0xFFF28B82),
  onError = Color(0xFF5A0F0B),
  errorContainer = Color(0xFF6B1E1A),
  onErrorContainer = Color(0xFFFBD5D2),
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RollCallTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColors else LightColors
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
