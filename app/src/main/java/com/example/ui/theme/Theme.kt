package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme =
  lightColorScheme(
    primary = CharcoalPrimary,
    onPrimary = PureWhite,
    primaryContainer = CharcoalContainer,
    onPrimaryContainer = CharcoalPrimary,
    secondary = CharcoalSecondary,
    onSecondary = PureWhite,
    secondaryContainer = GoldSoftBg,
    onSecondaryContainer = GoldDeepText,
    tertiary = MutedGold,
    onTertiary = PureWhite,
    tertiaryContainer = GoldSoftBg,
    onTertiaryContainer = GoldDeepText,
    background = IvoryBackground,
    onBackground = DeepText,
    surface = PureWhite,
    onSurface = DeepText,
    surfaceVariant = CharcoalContainer,
    onSurfaceVariant = MutedText,
    outline = WarmBorder,
    outlineVariant = WarmBorder,
    error = StatusUnpaidText,
    onError = PureWhite,
    errorContainer = StatusUnpaidBg,
    onErrorContainer = StatusUnpaidText,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = DarkGoldAccent,
    onPrimary = CharcoalPrimary,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkGoldAccent,
    secondary = MutedGold,
    onSecondary = CharcoalPrimary,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkText,
    tertiary = MutedGold,
    onTertiary = CharcoalPrimary,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = DarkGoldAccent,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = StatusUnpaidBg,
    onError = StatusUnpaidText,
    errorContainer = StatusUnpaidText,
    onErrorContainer = StatusUnpaidBg,
  )

val AlSheikhShapes =
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
  )

@Composable
fun AlSheikhTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AlSheikhTypography,
      shapes = AlSheikhShapes,
      content = content,
    )
  }
}
