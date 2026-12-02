package com.example.ui.theme

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class EndoLogExtendedColors(
  val cardBorder: Color,
  val caution: Color,
  val isFlareMode: Boolean,
  val heroContainer: Color,
  val heroBorder: Color,
  val iconBadgeContainer: Color,
)

@Immutable
data class EndoLogSpacing(
  val screenHorizontal: Dp = 16.dp,
  val sectionGap: Dp = 24.dp,
  val cardPadding: Dp = 18.dp,
  val itemGap: Dp = 14.dp,
  val labelControlGap: Dp = 10.dp,
)

val LocalEndoLogColors = staticCompositionLocalOf {
  EndoLogExtendedColors(
    cardBorder = WarmPaperBorder,
    caution = MutedAmber,
    isFlareMode = false,
    heroContainer = DeepMutedTealContainer.copy(alpha = 0.48f),
    heroBorder = DeepMutedTeal.copy(alpha = 0.25f),
    iconBadgeContainer = DeepMutedTealContainer,
  )
}

val LocalEndoLogSpacing = staticCompositionLocalOf { EndoLogSpacing() }

val LocalReducedMotion = staticCompositionLocalOf { false }

private val EndoLogLightColorScheme =
  lightColorScheme(
    primary = DeepMutedTeal,
    onPrimary = WarmPaperBackground,
    primaryContainer = DeepMutedTealContainer,
    onPrimaryContainer = InkPrimary,
    secondary = WarmClay,
    onSecondary = WarmPaperBackground,
    secondaryContainer = WarmClayContainer,
    onSecondaryContainer = InkPrimary,
    background = WarmPaperBackground,
    onBackground = InkPrimary,
    surface = WarmPaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmPaperSurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = WarmPaperSurfaceElevated,
    surfaceContainer = WarmPaperSurfaceSubtle,
    outline = WarmPaperBorder,
    error = MutedUrgentRed,
    onError = WarmPaperBackground,
  )

private val EndoLogFlareColorScheme =
  darkColorScheme(
    primary = FlareTeal,
    onPrimary = FlareOnTeal,
    primaryContainer = FlareTealContainer,
    onPrimaryContainer = FlareInkPrimary,
    secondary = FlareClay,
    onSecondary = FlareBackground,
    secondaryContainer = FlareClayContainer,
    onSecondaryContainer = FlareInkPrimary,
    background = FlareBackground,
    onBackground = FlareInkPrimary,
    surface = FlareSurface,
    onSurface = FlareInkPrimary,
    surfaceVariant = FlareSurfaceSubtle,
    onSurfaceVariant = FlareInkSecondary,
    surfaceContainerLow = FlareSurfaceElevated,
    surfaceContainer = FlareSurfaceSubtle,
    outline = FlareBorder,
    error = FlareUrgentRed,
    onError = FlareBackground,
  )

@Composable
fun EndoLogTheme(
  flareMode: Boolean = false,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val reduceMotion =
    remember(context) {
      runCatching {
        Settings.Global.getFloat(
          context.contentResolver,
          Settings.Global.ANIMATOR_DURATION_SCALE,
          1f,
        ) == 0f
      }.getOrDefault(false)
    }

  val colorScheme = if (flareMode) EndoLogFlareColorScheme else EndoLogLightColorScheme
  val extendedColors =
    if (flareMode) {
      EndoLogExtendedColors(
        cardBorder = FlareBorder,
        caution = FlareAmber,
        isFlareMode = true,
        heroContainer = FlareTealContainer.copy(alpha = 0.65f),
        heroBorder = FlareTeal.copy(alpha = 0.35f),
        iconBadgeContainer = FlareTealContainer,
      )
    } else {
      EndoLogExtendedColors(
        cardBorder = WarmPaperBorder,
        caution = MutedAmber,
        isFlareMode = false,
        heroContainer = DeepMutedTealContainer.copy(alpha = 0.45f),
        heroBorder = DeepMutedTeal.copy(alpha = 0.22f),
        iconBadgeContainer = DeepMutedTealContainer,
      )
    }

  // Flare Mode increases breathing room for tired eyes and shaky hands.
  val spacing =
    if (flareMode) {
      EndoLogSpacing(
        screenHorizontal = 16.dp,
        sectionGap = 24.dp,
        cardPadding = 20.dp,
        itemGap = 16.dp,
        labelControlGap = 10.dp,
      )
    } else {
      EndoLogSpacing()
    }

  CompositionLocalProvider(
    LocalEndoLogColors provides extendedColors,
    LocalEndoLogSpacing provides spacing,
    LocalReducedMotion provides reduceMotion,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = EndoLogTypography,
      shapes = EndoLogShapes,
      content = content,
    )
  }
}
