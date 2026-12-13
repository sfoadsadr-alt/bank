package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val PasargadDarkColorScheme =
  darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightObsidian,
    primaryContainer = ElevatedNavy,
    onPrimaryContainer = TextPrimary,
    secondary = EmeraldDeposit,
    onSecondary = MidnightObsidian,
    secondaryContainer = EmeraldSoftBg,
    onSecondaryContainer = EmeraldDeposit,
    tertiary = PasargadGold,
    onTertiary = MidnightObsidian,
    background = MidnightObsidian,
    onBackground = TextPrimary,
    surface = DeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = TextSecondary,
    error = CoralWithdrawal,
    onError = TextPrimary,
    outline = GlassCardBorder,
    outlineVariant = GlassSubtleBorder,
  )

private val PasargadShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun PasargadWalletTheme(
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    MaterialTheme(
      colorScheme = PasargadDarkColorScheme,
      typography = PasargadTypography,
      shapes = PasargadShapes,
      content = content,
    )
  }
}
