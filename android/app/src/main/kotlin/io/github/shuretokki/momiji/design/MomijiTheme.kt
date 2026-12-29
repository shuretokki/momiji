package io.github.shuretokki.momiji.design

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Corners
import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.appearance.Mode
import io.github.shuretokki.momiji.appearance.Scheme.Wallpaper
import io.github.shuretokki.momiji.appearance.Style

private const val PERCENT = 100f
private val LocalColors = compositionLocalOf<MomijiColors?> { null }
private val LocalText = compositionLocalOf<MomijiText?> { null }

internal data class TitleLabelStyle(
    val look: KindLabel = KindLabel.Above,
    val enabled: Boolean = false
)

internal val LocalKindLabel = compositionLocalOf { TitleLabelStyle() }

object MomijiTheme {
    val colors
        @Composable
        @ReadOnlyComposable
        get() = checkNotNull(LocalColors.current)
    val shapes: Shapes
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.shapes
    val text
        @Composable
        @ReadOnlyComposable
        get() = checkNotNull(LocalText.current)
}

/**
 * Apply Momiji's appearance, typography, and vibration preferences.
 *
 * Also match system bar icons to this appearance's light or dark mode
 * when an activity is available.
 *
 * @param appearance User preferences for this part of Momiji.
 * @param labelFormats Whether this theme shows format labels.
 * @param content Content that uses this theme.
 */
@Composable
fun MomijiTheme(
    appearance: Appearance = Appearance(),
    labelFormats: Boolean = false,
    content: @Composable () -> Unit
) {
    val (mode, style, corners, scheme) = appearance
    val dark = mode == Mode.Dark ||
        (mode == Mode.System && isSystemInDarkTheme())
    val accent = if (scheme == Wallpaper) wallpaperAccent() else null
    val colors = remember(appearance, dark, accent) {
        momijiColors(appearance, dark, accent)
    }
    val family = rememberFontFamily(appearance.typeface)
    val titleFamily = rememberFontFamily(
        appearance.titleTypeface
    )
    val text = remember(family, titleFamily, appearance) {
        MomijiText(
            family,
            titleFamily,
            heavy = style == Style.Soft,
            scale = appearance.textPercent / PERCENT
        )
    }
    val phone = LocalHapticFeedback.current
    val touch = if (appearance.vibration) phone else NoVibration
    val label = TitleLabelStyle(appearance.kindLabel, labelFormats)
    BarColors(dark)
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalText provides text,
        LocalKindLabel provides label,
        LocalContentColor provides colors.text,
        LocalHapticFeedback provides touch
    ) {
        MaterialTheme(
            colorScheme = colors.colorScheme(dark),
            shapes = corners.shapes(),
            typography = text.typography,
            motionScheme = momijiMotion
        ) { PlainWeight(keepBoldText = true, content) }
    }
}

private fun Corners.shapes(): Shapes {
    val square = this == Corners.Square
    return Shapes(
        small = if (square) RoundedCornerShape(11.dp) else CircleShape,
        medium = RoundedCornerShape(if (square) 6.dp else 12.dp),
        large = RoundedCornerShape(if (square) 14.dp else 22.dp)
    )
}

/**
 * Keep system bar icons readable against a page.
 *
 * Changes system bar icons only when an activity is available.
 *
 * @param dark Whether this page needs icons for a dark background.
 */
@Composable
private fun BarColors(dark: Boolean) {
    val win = LocalActivity.current?.window ?: return
    SideEffect {
        val bars = WindowCompat.getInsetsController(win, win.decorView)
        bars.isAppearanceLightStatusBars = !dark
        bars.isAppearanceLightNavigationBars = !dark
    }
}

/**
 * Show part of this app in other colors within an existing theme.
 *
 * @param colors Colors for content.
 * @param content Part that uses these colors.
 */
@Composable
internal fun RecoloredTheme(
    colors: MomijiColors,
    content: @Composable () -> Unit
) = CompositionLocalProvider(
    LocalColors provides colors,
    LocalContentColor provides colors.text
) {
    MaterialTheme(
        colorScheme = colors.colorScheme(colors.dark),
        content = content
    )
}

/**
 * Read Android's current system accent for a wallpaper scheme.
 *
 * @return System accent, or null on Android without dynamic colors.
 */
@Composable
@ReadOnlyComposable
internal fun wallpaperAccent(): Color? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val res = LocalResources.current
        Color(res.getColor(android.R.color.system_accent1_500, null))
    } else {
        null
    }

private fun MomijiColors.colorScheme(dark: Boolean) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = action,
        error = error,
        onPrimary = if (dark) Color.Black else Color.White,
        background = page,
        onBackground = text,
        surface = card,
        onSurface = text,
        onSurfaceVariant = textSoft,
        secondaryContainer = raised,
        onSecondaryContainer = text,
        surfaceContainerLow = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = raised,
        outline = textSoft,
        outlineVariant = raised
    )
