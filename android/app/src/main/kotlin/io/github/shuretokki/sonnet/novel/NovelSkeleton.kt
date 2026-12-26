package io.github.shuretokki.sonnet.novel

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.chapters.MIN_CHAPTER_HEIGHT_DP
import io.github.shuretokki.sonnet.design.CapsuleBone
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.TextBone
import io.github.shuretokki.sonnet.shared.Dimens

private val summaryShares = listOf(1f, 0.95f, 0.8f)
private val genreWidths = listOf(90.dp, 96.dp, 80.dp, 84.dp)
private val chapterShares = listOf(0.6f, 0.5f, 0.55f, 0.42f, 0.6f)

/** Hold a place for a summary and its genres. */
@Composable
internal fun AboutBones(modifier: Modifier = Modifier) = Column(
    modifier.padding(vertical = Dimens.spaceSm),
    Arrangement.spacedBy(12.dp)
) {
    Column(
        Modifier.padding(Dimens.spaceMd, 0.dp).padding(bottom = 16.dp)
    ) {
        for (share in summaryShares) {
            TextBone(
                SonnetTheme.text.body,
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
    ) { for (wide in genreWidths) CapsuleBone(Modifier.width(wide)) }
}

/** Hold a place for a chapter list. */
@Composable
internal fun ChapterBones(modifier: Modifier = Modifier) = Column(
    modifier.padding(horizontal = Dimens.spaceMd)
) {
    Box(Modifier.heightIn(min = 64.dp), Alignment.CenterStart) {
        TextBone(SonnetTheme.text.heading, Modifier.width(150.dp))
    }
    for (share in chapterShares) {
        Column(
            Modifier.heightIn(min = MIN_CHAPTER_HEIGHT_DP)
                .padding(vertical = Dimens.spaceSm),
            Arrangement.Center
        ) {
            TextBone(
                SonnetTheme.text.body,
                Modifier.fillMaxWidth(share)
            )
            TextBone(SonnetTheme.text.note, Modifier.width(84.dp))
        }
    }
}
