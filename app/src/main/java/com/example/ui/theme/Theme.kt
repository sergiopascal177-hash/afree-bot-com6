package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = CoralPrimary,
    onPrimary = CoralOnPrimary,
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = ColorTokens.CoralSoftTextDark,
    secondary = EmeraldSecondary,
    onSecondary = EmeraldOnSecondary,
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = ColorTokens.EmeraldSoftTextDark,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = ColorTokens.AmberSoftTextDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
  )

private val LightColorScheme =
  lightColorScheme(
    primary = CoralPrimary,
    onPrimary = CoralOnPrimary,
    primaryContainer = CoralContainerLight,
    onPrimaryContainer = ColorTokens.CoralSoftTextLight,
    secondary = ColorTokens.EmeraldLightPrimary,
    onSecondary = CoralOnPrimary,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = ColorTokens.EmeraldSoftTextLight,
    tertiary = ColorTokens.AmberLightPrimary,
    onTertiary = CoralOnPrimary,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = ColorTokens.AmberSoftTextLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
  )

private object ColorTokens {
  val CoralSoftTextDark = androidx.compose.ui.graphics.Color(0xFFFFB3C0)
  val CoralSoftTextLight = androidx.compose.ui.graphics.Color(0xFF9F1239)
  val EmeraldSoftTextDark = androidx.compose.ui.graphics.Color(0xFF6EE7B7)
  val EmeraldSoftTextLight = androidx.compose.ui.graphics.Color(0xFF065F46)
  val EmeraldLightPrimary = androidx.compose.ui.graphics.Color(0xFF059669)
  val AmberSoftTextDark = androidx.compose.ui.graphics.Color(0xFFFCD34D)
  val AmberSoftTextLight = androidx.compose.ui.graphics.Color(0xFF92400E)
  val AmberLightPrimary = androidx.compose.ui.graphics.Color(0xFFD97706)
}

val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
  )

@Composable
fun AfreeAutoLikeTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content
  )
}
