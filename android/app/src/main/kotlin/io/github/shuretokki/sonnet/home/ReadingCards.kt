package io.github.shuretokki.sonnet.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.RecordNote
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.library.ShelfHeading
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens

private const val HERO_NOTE_ALPHA = 0.78f

/** Offer to go on with a novel that was read last. */
@Composable
internal fun ContinueCard(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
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
            Modifier.width(76.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(
                novel.name,
                color = c.onHero,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = SonnetTheme.text.heading
            )
            Text(
                novel.place?.name.orEmpty(),
                color = c.onHero.copy(alpha = HERO_NOTE_ALPHA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = SonnetTheme.text.note
            )
            Spacer(Modifier.height(Dimens.spaceSm))
            CardButtons(novel, callbacks)
        }
    }
}

@Composable
private fun CardButtons(novel: NovelRecord, callbacks: ShelfCallbacks) =
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            { callbacks.onRead(novel) },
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
        IconButton({ callbacks.onNovel(novel.page()) }) {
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
    Row(
        modifier.clip(shape).background(c.card).outlined(shape)
            .novelClick(novel, callbacks)
            .padding(end = Dimens.spaceSm),
        Arrangement.spacedBy(10.dp),
        Alignment.CenterVertically
    ) {
        Cover(
            novel.cover.picture(novel.key.source),
            novel.name,
            Modifier.width(44.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(
                novel.name,
                color = c.text,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = SonnetTheme.text.note
            )
            RecordNote(novel)
        }
        if (novel.pinned) PinMark()
    }
}

@Composable
internal fun PinMark(modifier: Modifier = Modifier) = Icon(
    painterResource(R.drawable.ph_push_pin_fill),
    stringResource(R.string.pinned),
    modifier.size(16.dp),
    SonnetTheme.colors.action
)

@Composable
private fun Modifier.novelClick(
    novel: NovelRecord,
    callbacks: ShelfCallbacks
) = combinedClickable(
    role = Role.Button,
    onClickLabel = stringResource(R.string.resume),
    onLongClickLabel = stringResource(R.string.options),
    onLongClick = { callbacks.onHold(novel) },
    onClick = { callbacks.onRead(novel) }
).pressFeedback()
