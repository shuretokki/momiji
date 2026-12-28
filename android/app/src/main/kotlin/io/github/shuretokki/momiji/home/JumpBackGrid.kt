package io.github.shuretokki.momiji.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.options
import io.github.shuretokki.momiji.design.pressFeedback
import io.github.shuretokki.momiji.design.pressQuiet
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.RecordNote
import io.github.shuretokki.momiji.library.ShelfCallbacks
import io.github.shuretokki.momiji.library.ShelfHeading
import io.github.shuretokki.momiji.library.ShelfKind
import io.github.shuretokki.momiji.library.matchesKind
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.Cover
import io.github.shuretokki.momiji.source.CoverFace
import io.github.shuretokki.momiji.source.LabeledCover
import io.github.shuretokki.momiji.source.LabeledName
import io.github.shuretokki.momiji.source.LabeledNote
import io.github.shuretokki.momiji.source.ListCoverOptions
import io.github.shuretokki.momiji.source.TitleLabelPlace
import io.github.shuretokki.momiji.source.shownWhen
import io.github.shuretokki.momiji.source.titleLabels

private const val GRID_COLUMNS = 3
private const val GRID_TITLES = 6

/**
 * Pick up to six other reading records in shelf order.
 *
 * @receiver Shelf containing all reading records.
 * @param today Local date in days since January 1, 1970.
 * @param hero Featured title to omit, or null.
 * @param kind Selected format, or null for All.
 * @return Matching distinct titles, or an empty list.
 */
internal fun NovelShelf.jumpBackTitles(
    today: Long,
    hero: NovelRecord?,
    kind: TitleKind?
) = reading(today).asSequence()
    .filter { it.key != hero?.key && kind.matchesKind(it.kind) }
    .distinctBy { it.key }.take(GRID_TITLES).toList()

/**
 * Add a three-column reading grid and its View all shortcut.
 *
 * @receiver Home list that contains this grid between shelves.
 * @param novels Titles in reading order, excluding a featured title.
 * @param callbacks Actions for reading, options, and View all.
 * @param showKinds Whether to label known formats on these tiles.
 */
internal fun LazyListScope.jumpBackGrid(
    novels: List<NovelRecord>,
    callbacks: ShelfCallbacks,
    showKinds: Boolean
) {
    if (novels.isEmpty()) return
    item("jump-back-grid") {
        ShelfHeading(
            stringResource(R.string.jump_back_in),
            Modifier.animateItem().shelfGap(true)
        ) { callbacks.onList(ShelfKind.Reading) }
    }
    for ((i, row) in novels.chunked(GRID_COLUMNS).withIndex()) {
        val key = row.joinToString(prefix = "jump-back:") {
            it.key.toString()
        }
        item(key) {
            val gap = if (i == 0) 0.dp else Dimens.spaceTile
            Row(
                Modifier.animateItem().fillMaxWidth().padding(top = gap)
                    .padding(horizontal = Dimens.spaceMd),
                Arrangement.spacedBy(Dimens.spaceTile)
            ) {
                for (novel in row) {
                    JumpBackTile(
                        novel,
                        callbacks,
                        showKinds,
                        Modifier.weight(1f)
                    )
                }
                repeat(GRID_COLUMNS - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun JumpBackTile(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    showKinds: Boolean,
    modifier: Modifier = Modifier
) = Column(
    modifier.pressQuiet(hold = options { callbacks.onHold(novel) }) {
        callbacks.onRead(novel)
    }.pressFeedback()
) {
    val cover =
        ListCoverOptions(shownKind = novel.kind.shownWhen(showKinds))
    val labels =
        titleLabels(cover.shownKind, TitleLabelPlace.TileWithNote)
    LabeledCover(labels) {
        Cover(
            novel.cover.picture(novel.key.source),
            novel.name,
            Modifier.fillMaxWidth(),
            cover.shareKey,
            CoverFace.Glass
        )
    }
    LabeledName(
        novel.name,
        labels,
        MomijiTheme.text.note,
        maxLines = 1,
        modifier = Modifier.padding(top = Dimens.spaceSm)
    )
    LabeledNote(labels) { RecordNote(novel) }
}
