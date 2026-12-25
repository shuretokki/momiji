package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetColors
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.focusRing
import io.github.shuretokki.sonnet.design.pressFeedback

/**
 * Show page colors side by side.
 *
 * @param app Colors behind the choice that follows this app.
 * @param size Width of one choice, with its touch area.
 */
@Composable
internal fun Backgrounds(
    picked: ReaderBackground,
    app: SonnetColors,
    size: Dp,
    modifier: Modifier = Modifier,
    onPick: (ReaderBackground) -> Unit
) = Row(modifier.selectableGroup(), Arrangement.SpaceBetween) {
    val names = stringArrayResource(R.array.reader_backgrounds)
    for (choice in ReaderBackground.entries) {
        val mod = Modifier.size(size).semantics {
            contentDescription = names[choice.ordinal]
        }
        Swatch(choice.palette(app), choice == picked, mod) {
            onPick(choice)
        }
    }
}

@Composable
private fun Swatch(
    palette: ReaderPalette,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = SonnetTheme.colors
    val ring = if (selected) c.action else c.textSoft
    Box(
        modifier.pressFeedback().focusRing(CircleShape)
            .selectable(
                selected,
                interactionSource = null,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(4.dp).background(palette.page, CircleShape)
            .border(if (selected) 2.dp else 1.dp, ring, CircleShape),
        Alignment.Center
    ) {
        Text(
            "A",
            color = palette.text,
            style = SonnetTheme.text.label
        )
    }
}
