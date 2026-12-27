package io.github.shuretokki.sonnet.library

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
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.CoverSize
import io.github.shuretokki.sonnet.design.FadeMark
import io.github.shuretokki.sonnet.design.Hold
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pressArea
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.design.pressQuiet
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.sourceui.Cover

/**
 * Show one novel in a shelf.
 *
 * @param novel Page that this tile opens.
 * @param shares Whether its cover grows into that page. Only one tile
 *   on a screen may share a cover.
 * @param hold Action for a long press, or null.
 * @param note Line below its name.
 */
@Composable
internal fun ShelfTile(
    novel: NovelPage,
    onClick: () -> Unit,
    shares: Boolean = true,
    hold: Hold? = null,
    note: @Composable () -> Unit = {}
) = Column(
    Modifier.width(CoverSize.tile).pressQuiet(
        hold = hold,
        onClick = onClick
    ).pressFeedback()
) {
    Cover(
        novel.cover.picture(novel.source),
        novel.name,
        Modifier.fillMaxWidth(),
        novel.source.coverKey(novel.path).takeIf { shares },
        glass = true
    )
    Text(
        novel.name,
        Modifier.padding(top = Dimens.spaceSm),
        color = SonnetTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.note
    )
    note()
}

/** Show a named row of tiles. */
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

/** Name a section, with an optional way to its full list. */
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
        color = SonnetTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.heading
    )
    if (onMore != null) {
        Text(
            stringResource(R.string.view_all),
            Modifier.pressArea(
                SonnetTheme.shapes.small,
                PaddingValues(Dimens.spaceXs, Dimens.spaceSm),
                onClick = onMore
            ).padding(Dimens.spaceTile, Dimens.spaceXs),
            color = SonnetTheme.colors.textSoft,
            style = SonnetTheme.text.note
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

@Composable
internal fun SoftNote(text: String, modifier: Modifier = Modifier) =
    Text(
        text,
        modifier,
        color = SonnetTheme.colors.textSoft,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.label
    )

/** Say how many chapters are new, or where reading stopped. */
@Composable
internal fun RecordNote(novel: NovelRecord) {
    val count = novel.newCount
    if (count == 0) {
        SoftNote(novel.place?.name ?: novel.sourceName)
        return
    }
    Text(
        pluralStringResource(R.plurals.new_count, count, count),
        color = SonnetTheme.colors.action,
        maxLines = 1,
        style = SonnetTheme.text.label
    )
}

@Composable
internal fun PinMark(
    modifier: Modifier = Modifier,
    pinned: Boolean = true
) = FadeMark(Unit.takeIf { pinned }, modifier) {
    Icon(
        painterResource(R.drawable.ph_push_pin_fill),
        stringResource(R.string.pinned),
        Modifier.size(IconSize.small),
        SonnetTheme.colors.action
    )
}
