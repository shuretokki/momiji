package io.github.shuretokki.momiji.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.Typeface

/**
 * Pick a font from a menu that writes each name in its own letters.
 *
 * @param selected Font in use.
 * @param forInterface Whether to leave out fonts made for long texts.
 * @param onSelect Receives a tapped font after a menu close request.
 */
@Composable
internal fun FontSetting(
    selected: Typeface,
    forInterface: Boolean,
    onSelect: (Typeface) -> Unit
) = MenuSetting(
    stringResource(R.string.font),
    selected.displayName()
) { close ->
    val fonts = Typeface.entries.filter {
        !forInterface || it.forInterface
    }
    MenuRows(fonts) { font ->
        MenuRow(
            font.displayName(),
            {
                close()
                onSelect(font)
            },
            font == selected,
            family = rememberFontFamily(font)
        )
    }
}

@Composable
@ReadOnlyComposable
private fun Typeface.displayName() =
    labelResource?.let { stringResource(it) } ?: label.orEmpty()

internal val Typeface.labelResource: Int?
    get() = when (this) {
        Typeface.Inter -> R.string.font_default
        Typeface.Serif -> R.string.font_system_serif
        Typeface.System -> R.string.font_system
        else -> null
    }
