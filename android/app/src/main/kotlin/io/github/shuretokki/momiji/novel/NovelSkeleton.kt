package io.github.shuretokki.momiji.novel

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.design.CapsuleBone
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.TextBone
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Hold a place for a summary and its genres.
 *
 * @param modifier Layout for this placeholder column.
 */
@Composable
internal fun AboutBones(modifier: Modifier = Modifier) = Column(
    modifier.padding(vertical = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceTile)
) {
    Column(
        Modifier.padding(Dimens.spaceMd, 0.dp).padding(
            bottom = Dimens.spaceMd
        )
    ) {
        for (share in summaryShares) {
            TextBone(
                MomijiTheme.text.body,
                Modifier.fillMaxWidth(share)
            )
        }
    }
    Row(
        Modifier.horizontalScroll(
            rememberScrollState(),
            enabled = false
        )
            .padding(horizontal = Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        repeat(GENRE_BONES) { CapsuleBone(Modifier.width(GENRE_BONE)) }
    }
}

private val summaryShares = listOf(1f, 0.95f, 0.8f)
private val GENRE_BONE = 88.dp
private const val GENRE_BONES = 4
