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

private val LightColorScheme = lightColorScheme(
  primary = WorkshopSlateDark,
  onPrimary = Color.White,
  primaryContainer = DiagnosticGoldSoft,
  onPrimaryContainer = WorkshopSlateDark,
  secondary = DiagnosticBlue,
  onSecondary = Color.White,
  secondaryContainer = DiagnosticBlueSoft,
  onSecondaryContainer = DiagnosticBlue,
  tertiary = DiagnosticGoldDark,
  onTertiary = Color.White,
  background = LightBackground,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  outline = LightOutline,
  outlineVariant = LightSurfaceVariant,
  error = StatusOpenContent,
  onError = Color.White,
  errorContainer = StatusOpenContainer,
  onErrorContainer = StatusOpenContent,
)

private val DarkColorScheme = darkColorScheme(
  primary = DiagnosticGold,
  onPrimary = WorkshopSlateDark,
  primaryContainer = WorkshopSlateMid,
  onPrimaryContainer = DiagnosticGold,
  secondary = Color(0xFF8BB7FF),
  onSecondary = WorkshopSlateDark,
  secondaryContainer = Color(0xFF1A345B),
  onSecondaryContainer = Color(0xFFD6E6FF),
  tertiary = DiagnosticGold,
  onTertiary = WorkshopSlateDark,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
  outlineVariant = DarkSurfaceVariant,
  error = Color(0xFFFF8A80),
  onError = Color(0xFF5A0005),
  errorContainer = Color(0xFF5E1715),
  onErrorContainer = Color(0xFFFFDAD6),
)

val StoringLogShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
)

@Composable
fun StoringLogTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = StoringLogTypography,
    shapes = StoringLogShapes,
    content = content,
  )
}
