package com.simobr.spotthechameleon.core.designsystem.theme

import android.provider.Settings
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext

val LocalChameleonTypography = staticCompositionLocalOf { ChameleonTypography() }
val LocalChameleonMotion = staticCompositionLocalOf { ChameleonMotion() }

/** M3 roles mapped onto the kit palette, so stock M3 pieces (sheet, dialog, nav bar) use it. */
private val ChameleonColorScheme = lightColorScheme(
    primary = ChameleonColors.Jungle,
    onPrimary = ChameleonColors.Card,
    primaryContainer = ChameleonColors.LeafTint,
    onPrimaryContainer = ChameleonColors.Ink,
    secondary = ChameleonColors.LeafDeep,
    onSecondary = ChameleonColors.Ink,
    secondaryContainer = ChameleonColors.Leaf,
    onSecondaryContainer = ChameleonColors.Ink,
    tertiary = ChameleonColors.Sun,
    onTertiary = ChameleonColors.Ink,
    tertiaryContainer = ChameleonColors.SunSoft,
    onTertiaryContainer = ChameleonColors.Ink,
    background = ChameleonColors.Surface,
    onBackground = ChameleonColors.Ink,
    surface = ChameleonColors.Surface,
    onSurface = ChameleonColors.Ink,
    surfaceVariant = ChameleonColors.Nav,
    onSurfaceVariant = ChameleonColors.Ink2,
    surfaceContainerLowest = ChameleonColors.Card,
    surfaceContainerLow = ChameleonColors.Card,
    surfaceContainer = ChameleonColors.Nav,
    surfaceContainerHigh = ChameleonColors.Card,
    surfaceContainerHighest = ChameleonColors.Card,
    inverseSurface = ChameleonColors.Ink,
    inverseOnSurface = ChameleonColors.Surface,
    inversePrimary = ChameleonColors.Leaf,
    error = ChameleonColors.Error,
    onError = ChameleonColors.Card,
    outline = ChameleonColors.Outline,
    outlineVariant = ChameleonColors.TimerTrack,
    scrim = ChameleonColors.Ink,
)

private fun ChameleonTypography.toMaterial() = Typography(
    displayLarge = display,
    headlineLarge = headline,
    headlineMedium = headline,
    titleLarge = title,
    titleMedium = label,
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = caption,
    labelLarge = buttonLabel,
    labelMedium = chip,
    labelSmall = caption,
)

/** Shapes from the radius tokens. */
object ChameleonShapes {
    val sm: Shape = RoundedCornerShape(ChameleonRadii.sm)
    val md: Shape = RoundedCornerShape(ChameleonRadii.md)
    val mdLarge: Shape = RoundedCornerShape(ChameleonRadii.mdLarge)
    val lg: Shape = RoundedCornerShape(ChameleonRadii.lg)
    val xl: Shape = RoundedCornerShape(ChameleonRadii.xl)
    val hideCardPanel: Shape = RoundedCornerShape(ChameleonRadii.hideCardPanel)
    val sheetBadge: Shape = RoundedCornerShape(ChameleonRadii.sheetBadge)
    val unlockBar: Shape = RoundedCornerShape(ChameleonRadii.unlockBar)
    /** 20: the art header, square on top, radius 28 at the bottom. */
    val speciesHeader: Shape = RoundedCornerShape(bottomStart = ChameleonRadii.speciesHeader, bottomEnd = ChameleonRadii.speciesHeader)
    /** 05: the Jungle header, square on top, radius xl 28 at the bottom. */
    val homeHeader: Shape = RoundedCornerShape(bottomStart = ChameleonRadii.xl, bottomEnd = ChameleonRadii.xl)
    val homeGuideBar: Shape = RoundedCornerShape(ChameleonRadii.guideBar)
    /** radius.full (buttons, crickets chip). */
    val full: Shape = CircleShape
}

/**
 * The one theme. Colours and dimensions are fixed objects ([ChameleonColors], [ChameleonSpacing], …);
 * typography and motion travel as CompositionLocals so tests and "Remove animations" can swap them.
 */
@Composable
fun ChameleonTheme(
    reduceMotion: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reduced = reduceMotion ?: remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val typography = remember { ChameleonTypography() }
    CompositionLocalProvider(
        LocalChameleonTypography provides typography,
        LocalChameleonMotion provides ChameleonMotion(reduced),
    ) {
        MaterialTheme(
            colorScheme = ChameleonColorScheme,
            typography = remember(typography) { typography.toMaterial() },
            content = content,
        )
    }
}

/** Accessors: `ChameleonTheme.type.title`, `ChameleonTheme.colors.Ink`, … */
object ChameleonTheme {
    val colors: ChameleonColors get() = ChameleonColors
    val spacing: ChameleonSpacing get() = ChameleonSpacing
    val radii: ChameleonRadii get() = ChameleonRadii
    val shapes: ChameleonShapes get() = ChameleonShapes
    val elevation: ChameleonElevation get() = ChameleonElevation
    val borders: ChameleonBorders get() = ChameleonBorders
    val sizes: ChameleonSizes get() = ChameleonSizes
    val alpha: ChameleonAlpha get() = ChameleonAlpha
    val tile: ChameleonTileGeometry get() = ChameleonTileGeometry

    val type: ChameleonTypography
        @Composable @ReadOnlyComposable get() = LocalChameleonTypography.current

    val motion: ChameleonMotion
        @Composable @ReadOnlyComposable get() = LocalChameleonMotion.current
}
