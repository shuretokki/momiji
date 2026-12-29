package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.pressQuiet
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.coverPicture
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.Cover
import io.github.shuretokki.momiji.source.CoverFace

/**
 * Preview up to six genres in two columns with matching cover artwork.
 *
 * @param genres Ordered groups to display.
 * @param onGenre Opens titles with a selected label.
 */
@Composable
internal fun GenreCards(
    genres: GenreGroups,
    onGenre: (String) -> Unit
) {
    val gap = Arrangement.spacedBy(Dimens.spaceTile)
    val rows = genres.groups.take(GENRE_PREVIEW_COUNT).chunked(2)
    Column(verticalArrangement = gap) {
        for (pair in rows) {
            Row(horizontalArrangement = gap) {
                for (group in pair) {
                    GenreCard(
                        group,
                        { onGenre(group.name) },
                        Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * Explain missing genres and offer installed source catalogs.
 *
 * @param onSources Opens installed sources.
 */
@Composable
internal fun GenreNotice(onSources: () -> Unit) = EmptyNotice(
    R.drawable.solar_notebook_minimalistic,
    stringResource(R.string.browse_no_genres),
    stringResource(R.string.browse_no_genres_note)
) {
    MomijiButton(stringResource(R.string.browse_all_sources), onSources)
}

@Composable
private fun GenreCard(
    genre: BrowseGenre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MomijiTheme.shapes.large
    Column(
        modifier.heightIn(min = GENRE_CARD_DP.dp)
            .pressQuiet(shape, onClick = onClick)
            .surface(shape, MomijiTheme.colors.card)
    ) {
        Text(
            genre.name,
            Modifier.padding(
                start = Dimens.spaceMd,
                end = Dimens.spaceMd,
                top = Dimens.spaceTile
            ),
            color = MomijiTheme.colors.text,
            style = MomijiTheme.text.name.copy(
                lineBreak = LineBreak.Heading
            )
        )
        val art = genre.titles.asSequence()
            .filter { !it.cover.isNullOrBlank() }
            .distinctBy { it.cover }.take(2).toList()
        val front = art.firstOrNull()
        val back = art.getOrNull(1)
        GenreArtwork(front, back)
    }
}

@Composable
private fun GenreArtwork(front: NovelRecord?, back: NovelRecord?) {
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val sign = if (ltr) 1 else -1
    Box(
        Modifier.fillMaxWidth().shapeHeight(GENRE_ART_DP.dp)
            .clipToBounds()
    ) {
        if (back != null) {
            Cover(
                back.coverPicture(),
                back.name,
                Modifier.align(Alignment.TopEnd)
                    .offset(
                        x = -REAR_COVER_INSET_DP.dp,
                        y = Dimens.spaceMd
                    )
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .width(GENRE_COVER_DP.dp)
                    .rotate(-sign * FAN_ANGLE_DEG),
                face = CoverFace.Wordless
            )
        }
        if (front != null) {
            Cover(
                front.coverPicture(),
                front.name,
                Modifier.align(Alignment.TopEnd)
                    .offset(x = -Dimens.spaceTile, y = Dimens.spaceSm)
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .width(GENRE_COVER_DP.dp)
                    .rotate(sign * FAN_ANGLE_DEG),
                face = CoverFace.Wordless
            )
        }
    }
}

private const val GENRE_PREVIEW_COUNT = 6
private const val GENRE_CARD_DP = 104
private const val GENRE_ART_DP = 72
private const val GENRE_COVER_DP = 56
private const val REAR_COVER_INSET_DP = 40
private const val FAN_ANGLE_DEG = 8f
