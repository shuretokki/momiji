package io.github.shuretokki.sonnet.library

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.design.Hold
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.RowPress
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Show a novel by its name, for sources without covers.
 *
 * @param name Novel name.
 * @param onClick This action runs when a person presses this row.
 * @param modifier Place in a card, from [cardRow].
 * @param hold Long-press action, or null to ignore a long press.
 */
@Composable
internal fun TitleRow(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hold: Hold? = null
) = PressRow(
    onClick,
    modifier.heightIn(min = RowSize.plain),
    press = RowPress(hold = hold)
) {
    Text(
        name,
        Modifier.padding(vertical = Dimens.spaceXs),
        color = SonnetTheme.colors.text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.name
    )
}
