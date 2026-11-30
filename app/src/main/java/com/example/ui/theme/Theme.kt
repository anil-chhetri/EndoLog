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
)

@Immutable
data class EndoLogSpacing(
  val screenHorizontal: Dp = 16.dp,
  val sectionGap: Dp = 24.dp,
  val cardPadding: Dp = 16.dp,
  val itemGap: Dp = 12.dp,
  val labelControlGap: Dp = 8.dp,
)

val LocalEndoLogColors = staticCompositionLocalOf {
  EndoLogExtendedColors(
    cardBorder = WarmPaperBorder,
    caution = MutedAmber,
    isFlareMode = false,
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
      )
    } else {
      EndoLogExtendedColors(
        cardBorder = WarmPaperBorder,
        caution = MutedAmber,
        isFlareMode = false,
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
        labelControlGap = 8.dp,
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
