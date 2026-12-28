package io.github.shuretokki.momiji.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.CoverSize
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.RecoloredTheme
import io.github.shuretokki.momiji.design.RowPress
import io.github.shuretokki.momiji.design.onPage
import io.github.shuretokki.momiji.design.options
import io.github.shuretokki.momiji.design.pressFeedback
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.library.CoverOrigin
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.PinMark
import io.github.shuretokki.momiji.library.RecordNote
import io.github.shuretokki.momiji.library.ShelfCallbacks
import io.github.shuretokki.momiji.library.ShelfHeading
import io.github.shuretokki.momiji.library.ShelfKind
import io.github.shuretokki.momiji.library.coverPicture
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.Cover
import io.github.shuretokki.momiji.source.CoverFace
import io.github.shuretokki.momiji.source.LabeledName
import io.github.shuretokki.momiji.source.LabeledNote
import io.github.shuretokki.momiji.source.TitleLabelPlace
import io.github.shuretokki.momiji.source.titleLabels

private const val CARD = "continue"

/**
 * Offer to go on with a novel that was read last.
 *
 * @param novel Record with its last chapter and cover.
 * @param callbacks Actions for resuming, opening chapters, and options.
 * @param origin Tracks whether this card supplies a cover transition.
 * @param modifier Layout for this card.
 */
@Composable
internal fun ContinueCard(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin,
    modifier: Modifier = Modifier
) {
    val c = MomijiTheme.colors
    val shape = MomijiTheme.shapes.large
    PressRow(
        { callbacks.onRead(novel) },
        modifier.padding(horizontal = Dimens.spaceMd)
            .surface(shape, c.hero),
        PressRowLayout(
            PaddingValues(Dimens.spaceTile),
            Dimens.spaceTile
        ),
        novelPress(novel, callbacks)
    ) {
        Cover(
            novel.coverPicture(),
            novel.name,
            Modifier.width(CoverSize.card),
            novel.key.source.coverKey(novel.key.path)
                .takeIf { origin.isFrom(CARD) }
        )
        Column(Modifier.weight(1f)) {
            CardNames(novel)
            CardButtons({ callbacks.onRead(novel) }) {
                origin.set(CARD)
                callbacks.onNovel(novel.page())
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun novelPress(novel: NovelRecord, callbacks: ShelfCallbacks) =
    RowPress(
        stringResource(R.string.resume),
        hold = options { callbacks.onHold(novel) }
    )

@Composable
private fun CardNames(novel: NovelRecord) = Column {
    val color = MomijiTheme.colors.onHero
    val label = titleLabels(novel.kind, TitleLabelPlace.Heading, color)
    LabeledName(
        novel.name,
        label,
        MomijiTheme.text.heading,
        maxLines = 2
    )
    val name = novel.place?.name.orEmpty()
    LabeledNote(label, hasChapter = name.isNotBlank()) {
        Text(
            name,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.note
        )
    }
}

@Composable
private fun CardButtons(onRead: () -> Unit, onNovel: () -> Unit) = Row(
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
    verticalAlignment = Alignment.CenterVertically
) {
    MomijiButton(
        onRead,
        look = ButtonLook.Light,
        size = ButtonSize.Compact
    ) {
        Icon(
            painterResource(R.drawable.solar_play_fill),
            null,
            Modifier.size(IconSize.small)
        )
        Text(
            stringResource(R.string.resume),
            Modifier.padding(start = Dimens.spaceXs)
        )
    }
    PlainIconButton(
        R.drawable.solar_list,
        stringResource(R.string.chapters_title),
        onNovel,
        MomijiTheme.colors.onHero
    )
}

/**
 * Add paired shortcuts to other novels in progress if any are supplied.
 *
 * @param novels Reading records in display order.
 * @param callbacks Actions for resuming, showing options, or opening
 *     a full reading list.
 */
internal fun LazyListScope.alsoReading(
    novels: List<NovelRecord>,
    callbacks: ShelfCallbacks
) {
    if (novels.isEmpty()) return
    item("also-reading") {
        ShelfHeading(
            stringResource(R.string.jump_back_in),
            Modifier.animateItem().padding(top = PageSize.shelf)
        ) { callbacks.onList(ShelfKind.Reading) }
    }
    for ((i, pair) in novels.chunked(2).withIndex()) {
        val key = arrayListOf("also")
        for (novel in pair) {
            val id = novel.key
            key += listOf(id.source.listUrl, id.source.id, id.path.text)
        }
        item(key) {
            val gap = if (i == 0) 0.dp else Dimens.spaceSm
            val mod = Modifier.animateItem().padding(top = gap)
                .padding(horizontal = Dimens.spaceMd)
            TilePair(pair.first(), pair.getOrNull(1), callbacks, mod)
        }
    }
}

@Composable
private fun TilePair(
    first: NovelRecord,
    second: NovelRecord?,
    callbacks: ShelfCallbacks,
    modifier: Modifier = Modifier
) = Row(modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
    ReadingTile(first, callbacks, Modifier.weight(1f))
    if (second == null) {
        Spacer(Modifier.weight(1f))
    } else {
        ReadingTile(second, callbacks, Modifier.weight(1f))
    }
}

@Composable
private fun ReadingTile(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    modifier: Modifier = Modifier
) {
    val c = MomijiTheme.colors
    val shape = MomijiTheme.shapes.medium
    val onCover = remember(c) { c.onPage(Color.Black, Color.White) }
    RecoloredTheme(onCover) {
        PressRow(
            { callbacks.onRead(novel) },
            modifier.pressFeedback().surface(shape, c.card),
            PressRowLayout.Bare,
            novelPress(novel, callbacks)
        ) { TileFace(novel) }
    }
}

private val TILE_HEIGHT = 112.dp

// faces and titles sit in an upper part of most covers.
private val coverPart = BiasAlignment.Vertical(bias = -0.5f)

@Composable
private fun TileFace(novel: NovelRecord) =
    Box(Modifier.fillMaxWidth().heightIn(min = TILE_HEIGHT)) {
        Cover(
            novel.coverPicture(),
            novel.name,
            Modifier.matchParentSize()
                .wrapContentHeight(coverPart, unbounded = true),
            face = CoverFace.Wordless
        )
        TileText(novel, Modifier.align(Alignment.BottomStart))
        PinMark(
            Modifier.align(Alignment.TopEnd).padding(Dimens.spaceSm),
            pinned = novel.pinned
        )
    }

private const val SHADE_MIDDLE_ALPHA = 0.6f
private const val SHADE_END_ALPHA = 0.88f
private val tileShade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.45f to Color.Black.copy(alpha = SHADE_MIDDLE_ALPHA),
    1f to Color.Black.copy(alpha = SHADE_END_ALPHA)
)

@Composable
private fun TileText(
    novel: NovelRecord,
    modifier: Modifier = Modifier
) = Column(
    modifier.fillMaxWidth().background(tileShade).padding(
        start = Dimens.spaceTile,
        top = Dimens.spaceXl,
        end = Dimens.spaceTile,
        bottom = Dimens.spaceSm
    )
) {
    val label = titleLabels(novel.kind, TitleLabelPlace.TextRowWithNote)
    LabeledName(
        novel.name,
        label,
        MomijiTheme.text.tile,
        maxLines = 1
    )
    RecordNote(novel, label)
}
