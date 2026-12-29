package io.github.shuretokki.momiji.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import io.github.shuretokki.momiji.R

/**
 * Name a page to open, with a note below its name.
 *
 * @param icon Drawable resource for a decorative leading icon.
 * @param title Visible name of this destination.
 * @param note Supporting text below this name.
 * @param onClick Opens this destination.
 */
@Composable
internal fun LinkRow(
    @DrawableRes icon: Int,
    title: String,
    note: String,
    onClick: () -> Unit
) = PressRow(onClick) {
    val c = MomijiTheme.colors
    Icon(
        painterResource(icon),
        null,
        Modifier.size(IconSize.medium),
        c.text
    )
    Column(Modifier.weight(1f)) {
        Text(title, color = c.text, style = MomijiTheme.text.name)
        Text(note, color = c.textSoft, style = MomijiTheme.text.note)
    }
    Icon(
        painterResource(R.drawable.solar_alt_arrow_right),
        null,
        Modifier.size(IconSize.small).mirrorInRtl(),
        c.textSoft
    )
}
