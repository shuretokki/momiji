package io.github.shuretokki.sonnet.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetColors
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.sonnetColors
import io.github.shuretokki.sonnet.design.wallpaperAccent
import io.github.shuretokki.sonnet.shared.Dimens

private const val SWATCH_COLUMNS = 3

@Composable
internal fun SchemeChoices(
    appearance: Appearance,
    onSelect: (Scheme) -> Unit
) {
    val accent = wallpaperAccent()
    val names = stringArrayResource(R.array.appearance_schemes)
    val dark = SonnetTheme.colors.dark
    val schemes = Scheme.entries.filter {
        it != Scheme.Wallpaper || accent != null
    }
    val gap = Arrangement.spacedBy(Dimens.spaceSm)
    Column(Modifier.selectableGroup(), gap) {
        Text(
            stringResource(R.string.colour),
            Modifier.semantics { heading() },
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
        schemes.chunked(SWATCH_COLUMNS).forEach { row ->
            Row(horizontalArrangement = gap) {
                row.forEach { key ->
                    Swatch(
                        names[key.ordinal],
                        sonnetColors(
                            appearance.style,
                            key,
                            dark,
                            appearance.black,
                            accent
                        ),
                        key == appearance.scheme,
                        { onSelect(key) },
                        Modifier.weight(1f)
                    )
                }
                repeat(SWATCH_COLUMNS - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Swatch(
    name: String,
    colors: SonnetColors,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = SonnetTheme.shapes.large
    val ring = if (selected) {
        SonnetTheme.colors.text
    } else {
        Color.Transparent
    }
    Text(
        name,
        modifier.border(2.dp, ring, shape).padding(4.dp)
            .heightIn(min = 48.dp).clip(shape).background(colors.hero)
            .selectable(
                selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(vertical = Dimens.spaceMd),
        color = colors.onHero,
        textAlign = TextAlign.Center,
        style = SonnetTheme.text.label
    )
}
