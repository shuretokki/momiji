package io.github.shuretokki.momiji.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.shared.Dimens

private val BADGE_SIZE = 16.dp
private const val MAX_COUNT = 9

/**
 * Show a small number on a button only for positive counts.
 *
 * A screen reader skips this number. Include this count in your
 * button's accessible label.
 *
 * @param count Number to show. Counts above [MAX_COUNT] show that
 *     limit with a plus sign.
 * @param modifier Place on its button.
 */
@Composable
internal fun CountBadge(count: Int, modifier: Modifier = Modifier) =
    FadeMark(count.takeIf { it > 0 }, modifier) { shown ->
        BadgeNumber(shown)
    }

@Composable
private fun BadgeNumber(count: Int) {
    Text(
        if (count > MAX_COUNT) {
            stringResource(R.string.over_nine)
        } else {
            count.toString()
        },
        Modifier.clearAndSetSemantics {}
            .background(MomijiTheme.colors.action, CircleShape)
            .defaultMinSize(BADGE_SIZE, BADGE_SIZE)
            .wrapContentHeight()
            .padding(horizontal = Dimens.spaceXs),
        color = MomijiTheme.colors.page,
        textAlign = TextAlign.Center,
        style = MomijiTheme.text.label.copy(
            fontSize = 11.sp,
            lineHeight = 12.sp
        )
    )
}
