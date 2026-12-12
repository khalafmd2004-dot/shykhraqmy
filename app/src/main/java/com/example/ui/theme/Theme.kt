package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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
    surfaceVariant = SurfaceTonal,
    onSurfaceVariant = MutedText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SurfaceTonal,
    surfaceContainer = SurfaceTonal,
    surfaceContainerHigh = SurfaceMuted,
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
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceTonal,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = StatusUnpaidBg,
    onError = StatusUnpaidText,
    errorContainer = StatusUnpaidText,
    onErrorContainer = StatusUnpaidBg,
  )

@Immutable
data class LiquidGlassPalette(
  val isDark: Boolean,
  val ambientTop: Color,
  val ambientBottom: Color,
  val ambientOrbGold: Color,
  val ambientOrbCool: Color,
  val glassSubtle: Color,
  val glassRegular: Color,
  val glassElevated: Color,
  val specularTopRim: Color,
  val specularBottomRim: Color,
  val glassBorder: Color,
  val innerSheenTop: Color,
  val innerSheenBottom: Color,
  val scrim: Color,
  val shadowColor: Color,
  val accentTint: Color,
  val accentSoftBg: Color,
)

private val LightGlassPalette = LiquidGlassPalette(
  isDark = false,
  ambientTop = IvoryAmbientTop,
  ambientBottom = IvoryAmbientBottom,
  ambientOrbGold = Color(0x2EC6A052),
  ambientOrbCool = Color(0x227A8CA8),
  glassSubtle = GlassLightSubtle,
  glassRegular = GlassLightRegular,
  glassElevated = GlassLightElevated,
  specularTopRim = Color(0xEBFFFFFF),
  specularBottomRim = Color(0x66D5CEC0),
  glassBorder = Color(0x99DCD6C8),
  innerSheenTop = Color(0x66FFFFFF),
  innerSheenBottom = Color(0x14F2EFE8),
  scrim = Color(0x52161513),
  shadowColor = Color(0x16141311),
  accentTint = GoldDeepText,
  accentSoftBg = GoldSoftBg.copy(alpha = 0.85f),
)

private val DarkGlassPalette = LiquidGlassPalette(
  isDark = true,
  ambientTop = DarkAmbientTop,
  ambientBottom = DarkAmbientBottom,
  ambientOrbGold = Color(0x26D5B675),
  ambientOrbCool = Color(0x1F56657D),
  glassSubtle = GlassDarkSubtle,
  glassRegular = GlassDarkRegular,
  glassElevated = GlassDarkElevated,
  specularTopRim = Color(0x3DFFFFFF),
  specularBottomRim = Color(0x14FFFFFF),
  glassBorder = GlassDarkBorder,
  innerSheenTop = Color(0x1CFFFFFF),
  innerSheenBottom = Color(0x05000000),
  scrim = Color(0x8009090A),
  shadowColor = Color(0x4D000000),
  accentTint = DarkGoldAccent,
  accentSoftBg = Color(0x2ED5B675),
)

val LocalLiquidGlassPalette = staticCompositionLocalOf { LightGlassPalette }

val AlSheikhShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun AlSheikhTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette

  CompositionLocalProvider(
    LocalLayoutDirection provides LayoutDirection.Rtl,
    LocalLiquidGlassPalette provides glassPalette,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AlSheikhTypography,
      shapes = AlSheikhShapes,
      content = content,
    )
  }
}
