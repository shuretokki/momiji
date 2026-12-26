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
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.shared.Dimens

/** Pick one page out of many in a row that scrolls sideways. */
@Composable
internal fun PageChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = SonnetTheme.colors
    Box(
        modifier.widthIn(min = 48.dp).semantics { selected = active }
            .pressArea(
                SonnetTheme.shapes.small,
                PaddingValues(vertical = 6.dp),
                onClick = onClick
            )
            .background(if (active) c.picked else SolidColor(c.raised))
            .heightIn(min = 36.dp)
            .padding(horizontal = Dimens.spaceMd),
        Alignment.Center
    ) {
        Text(
            label,
            color = if (active) c.onPicked else c.text,
            style = SonnetTheme.text.label
        )
    }
}
