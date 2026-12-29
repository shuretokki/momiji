package io.github.shuretokki.momiji.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.CoverSize
import io.github.shuretokki.momiji.design.FadeMark
import io.github.shuretokki.momiji.design.Hold
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.pressArea
import io.github.shuretokki.momiji.design.pressFeedback
import io.github.shuretokki.momiji.design.pressQuiet
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.Cover
import io.github.shuretokki.momiji.source.CoverFace
import io.github.shuretokki.momiji.source.LabeledCover
import io.github.shuretokki.momiji.source.LabeledName
import io.github.shuretokki.momiji.source.LabeledNote
import io.github.shuretokki.momiji.source.ListCoverOptions
import io.github.shuretokki.momiji.source.TitleLabelPlace
import io.github.shuretokki.momiji.source.TitleLabels
import io.github.shuretokki.momiji.source.titleLabels

/**
 * Show a novel's cover and title as a pressable shelf tile.
 *
 * @param novel Page that this tile opens.
 * @param onClick Action to run when a person presses this tile.
 * @param shares Whether its cover grows into that page. Only one tile
 *     per novel on a screen should share its cover.
 * @param hold Long-press action, or null to ignore a long press.
 * @param note Content below this title, or null for a tile without a
 *     note.
 */
@Composable
internal fun ShelfTile(
    novel: NovelPage,
    onClick: () -> Unit,
    shares: Boolean = true,
    hold: Hold? = null,
    note: @Composable (() -> Unit)? = null
) = ShelfTile(
    novel,
    onClick,
    ListCoverOptions(
        novel.source.coverKey(novel.path).takeIf { shares },
        kind = novel.kind ?: TitleKind.Novel
    ),
    hold,
    if (note == null) {
        null
    } else {
        { label ->
            LabeledNote(label, hasChapter = false, note)
        }
    }
)

/**
 * Show a title on a shelf with an optional label on its cover.
 *
 * @param novel Page that opens on a tap.
 * @param onClick Action that runs on a tap.
 * @param cover Format and cover options for this title.
 * @param hold Action that runs on a long press, or null if absent.
 * @param note Content below this title that receives label options.
 *     Pass null to omit this row.
 */
@Composable
internal fun ShelfTile(
    novel: NovelPage,
    onClick: () -> Unit,
    cover: ListCoverOptions,
    hold: Hold? = null,
    note: @Composable ((TitleLabels) -> Unit)? = null
) = Column(
    Modifier.width(CoverSize.tile).pressQuiet(
        hold = hold,
        onClick = onClick
    ).pressFeedback()
) {
    val place = if (note == null) {
        TitleLabelPlace.TileWithoutNote
    } else {
        TitleLabelPlace.TileWithNote
    }
    val labels = titleLabels(cover.kind, place)
    LabeledCover(labels) {
        Cover(
            novel.cover.picture(novel.source)
                ?.copy(loadingColor = cover.loadingColor),
            novel.name,
            Modifier.fillMaxWidth(),
            cover.shareKey,
            face = CoverFace.Glass
        )
    }
    LabeledName(
        novel.name,
        labels,
        MomijiTheme.text.note,
        maxLines = 1,
        modifier = Modifier.padding(top = Dimens.spaceSm)
    )
    note?.invoke(labels)
}

/**
 * Show a named row of tiles that scrolls sideways.
 *
 * @param title Section heading above these tiles.
 * @param modifier Layout for this heading and row together.
 * @param onMore Action for View all, or null to hide that action.
 * @param tiles Tile content in display order.
 */
@Composable
internal fun Shelf(
    title: String,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null,
    tiles: LazyListScope.() -> Unit
) = Column(modifier) {
    ShelfHeading(title, onMore = onMore)
    ShelfRow(tiles)
}

/**
 * Name a section, with an optional way to its full list.
 *
 * @param title Heading to display and identify to screen readers.
 * @param modifier Layout for this heading row.
 * @param onMore Action for View all, or null to hide that action.
 */
@Composable
internal fun ShelfHeading(
    title: String,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null
) = Row(
    modifier.fillMaxWidth().heightIn(min = RowSize.touch)
        .padding(start = Dimens.spaceMd),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        title,
        Modifier.weight(1f).semantics { heading() },
        color = MomijiTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MomijiTheme.text.heading
    )
    if (onMore != null) {
        Text(
            stringResource(R.string.view_all),
            Modifier.pressArea(
                MomijiTheme.shapes.small,
                PaddingValues(Dimens.spaceXs, Dimens.spaceSm),
                onClick = onMore
            ).padding(Dimens.spaceTile, Dimens.spaceXs),
            color = MomijiTheme.colors.textSoft,
            style = MomijiTheme.text.note
        )
    }
}

@Composable
private fun ShelfRow(content: LazyListScope.() -> Unit) {
    val state = rememberLazyListState()
    // a lazy row follows its first tile, even behind newer ones.
    SideEffect { state.holdStart() }
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = Dimens.spaceMd),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceTile),
        content = content
    )
}

private fun LazyListState.holdStart() {
    if (!isScrollInProgress && firstVisibleItemIndex == 0 &&
        firstVisibleItemScrollOffset == 0
    ) {
        requestScrollToItem(0)
    }
}

/**
 * Show secondary text on one line with an ellipsis if needed.
 *
 * @param text Short label to show beneath a title or cover.
 * @param modifier Layout or accessibility information for this label.
 */
@Composable
internal fun SoftNote(text: String, modifier: Modifier = Modifier) =
    Text(
        text,
        modifier,
        color = MomijiTheme.colors.textSoft,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MomijiTheme.text.label
    )

/**
 * Show a new chapter count, reading position, or source name.
 *
 * If new chapters exist, show their count. If this title has no new
 * chapters and no reading position, show its source name.
 *
 * @param novel Record whose reading or source details supply this note.
 * @param labels Active label look and kind for this title.
 */
@Composable
internal fun RecordNote(novel: NovelRecord, labels: TitleLabels) {
    val count = novel.newCount
    val name = if (count == 0) novel.place?.name else null
    LabeledNote(labels, hasChapter = !name.isNullOrBlank()) {
        if (count == 0) {
            SoftNote(name ?: novel.sourceName)
        } else {
            Text(
                pluralStringResource(R.plurals.new_count, count, count),
                color = MomijiTheme.colors.action,
                maxLines = 1,
                style = MomijiTheme.text.label
            )
        }
    }
}

/**
 * Mark a pinned novel with a pushpin that fades out when unpinned.
 *
 * @param modifier Position and padding for this mark.
 * @param pinned Whether this novel has a visible pin.
 */
@Composable
internal fun PinMark(
    modifier: Modifier = Modifier,
    pinned: Boolean = true
) = FadeMark(Unit.takeIf { pinned }, modifier) {
    Icon(
        painterResource(R.drawable.solar_pin_fill),
        stringResource(R.string.pinned),
        Modifier.size(IconSize.small),
        MomijiTheme.colors.action
    )
}
