package io.github.shuretokki.sonnet.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.Started
import io.github.shuretokki.sonnet.design.Cover
import io.github.shuretokki.sonnet.design.RecoloredTheme
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.onPage
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.library.CoverOrigin
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.RecordNote
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.library.ShelfHeading
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens

private const val HERO_NOTE_ALPHA = 0.78f
private val TILE_HEIGHT = 112.dp
private const val CARD = "continue"

// faces and titles sit in an upper part of most covers.
private val coverPart = BiasAlignment.Vertical(bias = -0.5f)
private val tileShade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.45f to Color.Black.copy(alpha = 0.6f),
    1f to Color.Black.copy(alpha = 0.88f)
)

/** Offer to go on with a novel that was read last. */
@Composable
internal fun ContinueCard(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin,
    modifier: Modifier = Modifier
) {
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.large
    Row(
        modifier.padding(Dimens.spaceMd, Dimens.spaceSm).fillMaxWidth()
            .clip(shape).background(c.hero).outlined(shape)
            .novelClick(novel, callbacks)
            .padding(12.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically
    ) {
        Cover(
            novel.cover.picture(novel.key.source),
            novel.name,
            Modifier.width(76.dp),
            novel.key.source.coverKey(novel.key.path)
                .takeIf { origin.isFrom(CARD) }
        )
        Column(Modifier.weight(1f)) {
            CardNames(novel)
            Spacer(Modifier.height(Dimens.spaceSm))
            CardButtons({ callbacks.onRead(novel) }) {
                origin.set(CARD)
                callbacks.onNovel(novel.page())
            }
        }
    }
}

@Composable
private fun CardNames(novel: NovelRecord) = Column {
    val color = SonnetTheme.colors.onHero
    Text(
        novel.name,
        color = color,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.heading
    )
    Text(
        novel.place?.name.orEmpty(),
        color = color.copy(alpha = HERO_NOTE_ALPHA),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.note
    )
}

@Composable
private fun CardButtons(onRead: () -> Unit, onNovel: () -> Unit) = Row(
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
    verticalAlignment = Alignment.CenterVertically
) {
    Button(
        onRead,
        Modifier.height(38.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color.Black
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Icon(
            painterResource(R.drawable.ph_play_fill),
            null,
            Modifier.size(15.dp)
        )
        Text(
            stringResource(R.string.resume),
            Modifier.padding(start = 6.dp)
        )
    }
    IconButton(onNovel) {
        Icon(
            painterResource(R.drawable.ph_list_bullets),
            stringResource(R.string.chapters_title),
            Modifier.size(22.dp),
            SonnetTheme.colors.onHero
        )
    }
}

/** Show other started novels in two columns. */
@Composable
internal fun AlsoReading(
    started: Started,
    callbacks: ShelfCallbacks,
    modifier: Modifier = Modifier
) = Column(modifier) {
    ShelfHeading(
        stringResource(R.string.also_reading),
        onMore = { callbacks.onList(ShelfKind.Reading) }
    )
    Column(
        Modifier.padding(horizontal = Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        for (pair in started.novels.chunked(2)) {
            TilePair(Started(pair), callbacks)
        }
    }
}

@Composable
private fun TilePair(pair: Started, callbacks: ShelfCallbacks) =
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)) {
        for (novel in pair.novels) {
            ReadingTile(novel, callbacks, Modifier.weight(1f))
        }
        if (pair.novels.size == 1) Spacer(Modifier.weight(1f))
    }

@Composable
private fun ReadingTile(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    modifier: Modifier = Modifier
) {
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.medium
    val onCover = remember(c) { c.onPage(Color.Black, Color.White) }
    RecoloredTheme(onCover) {
        Box(
            modifier.heightIn(min = TILE_HEIGHT)
                .pressFeedback().clip(shape)
                .background(c.card).outlined(shape)
                .novelClick(novel, callbacks)
        ) {
            Cover(
                novel.cover.picture(novel.key.source),
                title = "",
                Modifier.matchParentSize()
                    .wrapContentHeight(coverPart, unbounded = true)
            )
            TileText(novel, Modifier.align(Alignment.BottomStart))
            if (novel.pinned) {
                PinMark(
                    Modifier.align(Alignment.TopEnd)
                        .padding(Dimens.spaceSm)
                )
            }
        }
    }
}

@Composable
private fun TileText(
    novel: NovelRecord,
    modifier: Modifier = Modifier
) = Column(
    modifier.fillMaxWidth().background(tileShade).padding(
        start = 12.dp,
        top = 40.dp,
        end = 12.dp,
        bottom = 10.dp
    )
) {
    Text(
        novel.name,
        color = SonnetTheme.colors.text,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.note
    )
    RecordNote(novel)
}

@Composable
internal fun PinMark(modifier: Modifier = Modifier) = Icon(
    painterResource(R.drawable.ph_push_pin_fill),
    stringResource(R.string.pinned),
    modifier.size(16.dp),
    SonnetTheme.colors.action
)

@Composable
@ReadOnlyComposable
private fun Modifier.novelClick(
    novel: NovelRecord,
    callbacks: ShelfCallbacks
) = combinedClickable(
    role = Role.Button,
    onClickLabel = stringResource(R.string.resume),
    onLongClickLabel = stringResource(R.string.options),
    onLongClick = { callbacks.onHold(novel) },
    onClick = { callbacks.onRead(novel) }
)
