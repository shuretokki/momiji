package io.github.shuretokki.momiji.chapters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageChip
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.TextBone
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Offer numbered page buttons when chapters span multiple pages.
 *
 * @param selectedPage One-based page number to mark as selected.
 * @param totalPages Number of pages. One page hides this control.
 * @param onSelect Action that receives a one-based page number.
 */
@Composable
internal fun ChapterPages(
    selectedPage: Int,
    totalPages: Int,
    onSelect: (Int) -> Unit
) {
    if (totalPages == 1) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.spaceMd),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        items(totalPages) { index ->
            val page = index + 1
            PageChip(
                stringResource(R.string.chapter_page, page),
                page == selectedPage,
                onClick = { onSelect(page) }
            )
        }
    }
}

private val HEADING_BONE = 150.dp
private val NOTE_BONE = 84.dp
private val chapterShares = listOf(0.6f, 0.5f, 0.55f, 0.42f, 0.6f)

/**
 * Hold a place for a chapter list.
 *
 * @param modifier Layout for this placeholder column.
 */
@Composable
internal fun ChapterBones(modifier: Modifier = Modifier) = Column(
    modifier.padding(horizontal = Dimens.spaceMd)
) {
    Box(Modifier.heightIn(min = RowSize.tall), Alignment.CenterStart) {
        TextBone(MomijiTheme.text.heading, Modifier.width(HEADING_BONE))
    }
    for (share in chapterShares) {
        Column(
            Modifier.heightIn(min = MIN_CHAPTER_HEIGHT_DP)
                .padding(vertical = Dimens.spaceSm),
            Arrangement.Center
        ) {
            TextBone(
                MomijiTheme.text.body,
                Modifier.fillMaxWidth(share)
            )
            TextBone(MomijiTheme.text.note, Modifier.width(NOTE_BONE))
        }
    }
}
