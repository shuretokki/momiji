package io.github.shuretokki.sonnet.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.Typeface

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
    for (font in Typeface.entries) {
        if (forInterface && !font.forInterface) continue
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
private fun Typeface.displayName() = label ?: stringResource(
    if (this == Typeface.Serif) {
        R.string.font_system_serif
    } else {
        R.string.font_system
    }
)
