package io.github.shuretokki.sonnet.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.design.Hold
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.design.pressRow
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Show a novel by its name, for sources without covers.
 *
 * @param name Novel name.
 * @param modifier Place in a card, from [cardRow].
 * @param hold Action for a long press, or null.
 * @param onClick Action for a press.
 */
@Composable
internal fun TitleRow(
    name: String,
    modifier: Modifier = Modifier,
    hold: Hold? = null,
    onClick: () -> Unit
) = Box(
    modifier.fillMaxWidth().pressRow(hold = hold, onClick = onClick)
        .heightIn(min = RowSize.plain).padding(
            Dimens.spaceMd,
            Dimens.spaceTile
        ),
    Alignment.CenterStart
) {
    Text(
        name,
        color = SonnetTheme.colors.text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.name
    )
}
