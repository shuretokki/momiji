package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.shared.Dimens

private val COMPACT_HEIGHT = 36.dp
private val compactPadding = PaddingValues(horizontal = Dimens.spaceMd)

/** Show a small solid button for one action that stands out. */
@Composable
internal fun CompactButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) = Button(
    onClick,
    modifier.heightIn(min = COMPACT_HEIGHT),
    contentPadding = compactPadding
) { Text(label) }

/** Show a small grey button for actions that repeat in a list. */
@Composable
internal fun QuietButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val c = SonnetTheme.colors
    Button(
        onClick,
        modifier.heightIn(min = COMPACT_HEIGHT),
        enabled,
        colors = ButtonDefaults.buttonColors(
            c.raised,
            c.text,
            c.raised,
            c.text
        ),
        border = BorderStroke(1.dp, c.edge),
        contentPadding = compactPadding,
        content = content
    )
}
