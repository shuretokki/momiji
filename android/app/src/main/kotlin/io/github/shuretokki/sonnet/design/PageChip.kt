package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Show a page choice for a row that scrolls sideways.
 *
 * @param label Visible name of this page.
 * @param active Whether this is a selected page.
 * @param onClick Opens this page when pressed.
 * @param modifier Layout for this chip.
 */
@Composable
internal fun PageChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SonnetTheme.colors
    Box(
        modifier.widthIn(min = RowSize.touch).semantics {
            selected = active
        }
            .pressArea(
                SonnetTheme.shapes.small,
                PaddingValues(vertical = RowSize.chipInset),
                onClick = onClick
            )
            .background(if (active) c.hero else SolidColor(c.raised))
            .heightIn(min = RowSize.chip)
            .padding(horizontal = Dimens.spaceMd),
        Alignment.Center
    ) {
        Text(
            label,
            color = if (active) c.onHero else c.text,
            style = SonnetTheme.text.label
        )
    }
}
