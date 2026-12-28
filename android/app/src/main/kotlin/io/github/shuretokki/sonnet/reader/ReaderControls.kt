package io.github.shuretokki.sonnet.reader

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.FoldRow
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.PageBack
import io.github.shuretokki.sonnet.design.PageSize
import io.github.shuretokki.sonnet.design.PlainIconButton
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.PressRowLayout
import io.github.shuretokki.sonnet.design.RowPress
import io.github.shuretokki.sonnet.design.SliderScale
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetColors
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.ValueSlider
import io.github.shuretokki.sonnet.design.mirrorInRtl
import io.github.shuretokki.sonnet.design.softBar
import io.github.shuretokki.sonnet.design.surface
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Offer position, chapter navigation, and settings above a chapter.
 *
 * Show a return action when a different saved place takes priority.
 *
 * @param state Chapter navigation, settings, and saved place.
 * @param app App colors for a background choice in quick settings.
 * @param place List position to display and adjust with a slider.
 * @param actions Opens chapters and applies reader preferences.
 * @param links Routes from this reader to its full settings page.
 */
@Composable
internal fun ReaderControls(
    state: ReaderState,
    app: SonnetColors,
    place: LazyListState,
    actions: ReaderActions,
    links: ReaderLinks
) {
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    var exit by remember { mutableStateOf<Sheet?>(null) }
    Column(
        Modifier.navigationBarsPadding().padding(Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceSm),
        Alignment.CenterHorizontally
    ) {
        FoldRow(state.resume) { at ->
            BackToPlace(at) { actions.open(at.path) }
        }
        ControlCard(state, place, actions) { sheet = it }
    }
    when (val shown = sheet ?: exit) {
        Sheet.Chapters -> ChapterSheet(state, actions) { sheet = null }

        Sheet.Settings, Sheet.Comics -> ReaderSheet(
            state.settings ?: return,
            app,
            shown == Sheet.Comics,
            SheetCallbacks(
                actions::edit,
                onAll = {
                    exit = shown
                    sheet = null
                    links.onSettings(shown == Sheet.Comics)
                },
                onDismiss = {
                    exit = null
                    sheet = null
                }
            )
        )

        null -> Unit
    }
}

private enum class Sheet { Chapters, Settings, Comics }

internal class SheetCallbacks(
    val onEdit: ((ReaderSettings) -> ReaderSettings) -> Unit,
    val onAll: () -> Unit,
    val onDismiss: () -> Unit
)

/**
 * Offer a way back to a place that Continue still uses.
 *
 * @param at Saved place whose chapter labels this action.
 * @param onClick Opens that chapter when selected.
 */
@Composable
private fun BackToPlace(at: ReadingPlace, onClick: () -> Unit) =
    SonnetButton(onClick) {
        Icon(
            painterResource(R.drawable.ph_arrow_counter_clockwise),
            null,
            Modifier.size(IconSize.medium)
        )
        val number = at.name.chapterName().number
        Text(
            number?.let { stringResource(R.string.back_to_number, it) }
                ?: stringResource(R.string.back_to, at.name),
            Modifier.padding(start = Dimens.spaceSm),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

@Composable
private fun ControlCard(
    state: ReaderState,
    place: LazyListState,
    actions: ReaderActions,
    onSheet: (Sheet) -> Unit
) {
    val shape = SonnetTheme.shapes.large
    Column(
        Modifier.fillMaxWidth()
            .background(SonnetTheme.colors.page, shape)
            .surface(shape, SonnetTheme.colors.card)
            .padding(Dimens.spaceSm)
    ) {
        PlaceRow(state, place, actions::move)
        Row {
            SheetButton(R.drawable.ph_list, R.string.chapters_title) {
                actions.showListPage(state.openPage.page)
                onSheet(Sheet.Chapters)
            }
            SheetButton(R.drawable.ph_text_aa, R.string.settings) {
                val idx = place.firstVisibleItemIndex
                val comic = state.strip?.spot(idx)?.chapter?.isComic
                val kind = if (comic == true) {
                    Sheet.Comics
                } else {
                    Sheet.Settings
                }
                onSheet(kind)
            }
        }
    }
}

@Composable
private fun PlaceRow(
    state: ReaderState,
    place: LazyListState,
    onMove: (Int) -> Unit
) = Row(verticalAlignment = Alignment.CenterVertically) {
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.place_in_chapter)
    val strip = state.strip
    val spot by remember(place, strip) {
        derivedStateOf { strip?.spot(place.firstVisibleItemIndex) }
    }
    val last = spot?.last ?: 0
    val share by remember(place, strip) {
        derivedStateOf {
            when {
                strip == null -> 0f
                !place.canScrollForward -> 1f
                else -> spot?.progress ?: 0f
            }
        }
    }
    val scale = SliderScale { frac -> (frac * last).roundToInt() }
    StepButton(state, -1, onMove)
    ValueSlider(
        share,
        label,
        {
            val idx = scale.shownStep(it)
            val first = spot?.first ?: 0
            val _ = scope.launch { place.scrollToItem(first + idx) }
        },
        scale,
        Modifier.weight(1f)
    )
    StepButton(state, 1, onMove)
}

@Composable
private fun StepButton(
    state: ReaderState,
    step: Int,
    onMove: (Int) -> Unit
) {
    val (icon, label) = if (step > 0) {
        R.drawable.ph_caret_right_bold to R.string.next_chapter
    } else {
        R.drawable.ph_caret_left_bold to R.string.previous_chapter
    }
    PlainIconButton(
        icon,
        stringResource(label),
        if (state.canMove(step)) {
            { onMove(step) }
        } else {
            null
        }
    )
}

@Composable
private fun SheetButton(
    @DrawableRes icon: Int,
    label: Int,
    onClick: () -> Unit
) = SonnetButton(onClick, look = ButtonLook.Plain) {
    Icon(painterResource(icon), null, Modifier.size(IconSize.large))
    Text(
        stringResource(label),
        Modifier.padding(start = Dimens.spaceSm)
    )
}

/**
 * Identify a chapter and offer links back or to its novel page.
 *
 * @param chapter Chapter title to show under its novel name.
 * @param novel Novel name to show in this bar.
 * @param links Actions for leaving this reader or opening its novel.
 */
@Composable
internal fun ReaderTopBar(
    chapter: String,
    novel: String,
    links: ReaderLinks
) = Row(
    Modifier.softBar(SonnetTheme.colors.page).fillMaxWidth()
        .statusBarsPadding().heightIn(min = PageSize.strip)
        .padding(end = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceXs),
    Alignment.CenterVertically
) {
    PageBack(links.onBack)
    NovelLink(chapter, novel, links.onNovel)
}

/**
 * Name what a person reads.
 *
 * A press opens its novel page.
 *
 * @param chapter Current chapter title.
 * @param novel Novel name above this title.
 * @param onClick Opens this novel page when selected.
 */
@Composable
private fun NovelLink(
    chapter: String,
    novel: String,
    onClick: () -> Unit
) = PressRow(
    onClick,
    Modifier.clip(SonnetTheme.shapes.medium),
    PressRowLayout(PaddingValues(horizontal = Dimens.spaceSm)),
    RowPress(stringResource(R.string.open_novel))
) {
    val c = SonnetTheme.colors
    Column(Modifier.weight(1f)) {
        Text(
            novel,
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.name
        )
        Text(
            chapter,
            color = c.textSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.label
        )
    }
    Icon(
        painterResource(R.drawable.ph_caret_right),
        null,
        Modifier.size(IconSize.medium).mirrorInRtl(),
        c.textSoft
    )
}
