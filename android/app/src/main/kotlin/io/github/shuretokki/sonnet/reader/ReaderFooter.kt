package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

private val FADE_INSET = 28.dp
private const val SOLID_STOP = 0.55f

/**
 * Say quietly where a reader is while controls are hidden.
 *
 * Skip this footer until chapter content loads. Omit a time estimate
 * for chapters without words.
 *
 * @param state Loaded chapters and book position, when available.
 * @param layout Whether to show book position or web chapter name.
 * @param place List position used to estimate reading time left.
 */
@Composable
internal fun ReaderFooter(
    state: ReaderState,
    layout: ReaderLayout,
    place: LazyListState
) {
    val strip = state.strip ?: return
    val spot by remember(strip, place) {
        derivedStateOf { strip.spot(place.firstVisibleItemIndex) }
    }
    val position = state.position?.let {
        stringResource(R.string.chapter_of, it, state.chapterCount)
    }
    val start = when (layout) {
        ReaderLayout.Book -> position.orEmpty()
        ReaderLayout.Web -> spot.chapter.heading.name
    }
    val left = spot.chapter.minutesLeft(spot.item)
    val page = SonnetTheme.colors.page
    val fade = Brush.verticalGradient(
        0f to page.copy(alpha = 0f),
        SOLID_STOP to page
    )
    Row(
        Modifier.fillMaxWidth().background(fade)
            .navigationBarsPadding()
            .padding(
                start = Dimens.spaceLg,
                top = FADE_INSET,
                end = Dimens.spaceLg
            )
            .padding(bottom = Dimens.spaceSm)
    ) {
        FooterText(start, Modifier.weight(1f))
        left?.let {
            FooterText(
                pluralStringResource(R.plurals.minutes_left, it, it)
            )
        }
    }
}

@Composable
private fun FooterText(text: String, modifier: Modifier = Modifier) =
    Text(
        text,
        modifier,
        color = SonnetTheme.colors.textSoft,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.label
    )
