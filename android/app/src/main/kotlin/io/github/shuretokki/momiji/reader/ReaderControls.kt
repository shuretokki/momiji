package io.github.shuretokki.momiji.reader

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiColors
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageBack
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.RowPress
import io.github.shuretokki.momiji.design.SliderScale
import io.github.shuretokki.momiji.design.ValueSlider
import io.github.shuretokki.momiji.design.mirrorInRtl
import io.github.shuretokki.momiji.design.softBar
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.shared.Dimens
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
    app: MomijiColors,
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
        ControlCard(state, place, actions, links) { sheet = it }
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
    MomijiButton(onClick) {
        Icon(
            painterResource(R.drawable.solar_undo_left_round),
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
    links: ReaderLinks,
    onSheet: (Sheet) -> Unit
) {
    val shape = MomijiTheme.shapes.large
    Column(
        Modifier.fillMaxWidth()
            .background(MomijiTheme.colors.page, shape)
            .surface(shape, MomijiTheme.colors.card)
            .padding(Dimens.spaceSm)
    ) {
        val strip = state.strip
        val spot by remember(place, strip) {
            derivedStateOf { strip?.spot(place.firstVisibleItemIndex) }
        }
        PlaceRow(state, place, spot, actions::move)
        ControlActions(spot, state, links, actions, onSheet)
    }
}

@Composable
private fun ControlActions(
    spot: Spot?,
    state: ReaderState,
    links: ReaderLinks,
    actions: ReaderActions,
    onSheet: (Sheet) -> Unit
) = FlowRow(
    Modifier.fillMaxWidth(),
    Arrangement.SpaceBetween,
    Arrangement.Center,
    Alignment.CenterVertically
) {
    val settings = state.settings
    val menu = remember(spot?.chapter) {
        spot?.chapter?.let(canTranslate) == true
    }
    SheetButton(
        R.drawable.solar_hamburger_menu.takeUnless { menu },
        R.string.chapters_title
    ) {
        actions.showListPage(state.openPage.page)
        onSheet(Sheet.Chapters)
    }
    SheetButton(
        R.drawable.solar_text.takeUnless { menu },
        R.string.settings
    ) {
        val comic = spot?.chapter?.isComic
        val kind = if (comic == true) {
            Sheet.Comics
        } else {
            Sheet.Settings
        }
        onSheet(kind)
    }
    if (menu && spot != null && settings != null) {
        TranslationControl(spot, settings, links)
    }
}

@Composable
private fun PlaceRow(
    state: ReaderState,
    place: LazyListState,
    spot: Spot?,
    onMove: (Int) -> Unit
) = Row(verticalAlignment = Alignment.CenterVertically) {
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.place_in_chapter)
    val last = spot?.last ?: 0
    val share = when {
        spot == null -> 0f
        !place.canScrollForward -> 1f
        else -> spot.progress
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
        R.drawable.solar_alt_arrow_right to R.string.next_chapter
    } else {
        R.drawable.solar_alt_arrow_left to R.string.previous_chapter
    }
    PlainIconButton(
        icon,
        stringResource(label),
        if (state.canMove(step)) {
            { onMove(step) }
        } else {
            null
        },
        mirrorInRtl = true
    )
}

@Composable
private fun SheetButton(
    @DrawableRes icon: Int?,
    label: Int,
    onClick: () -> Unit
) = MomijiButton(onClick, look = ButtonLook.Plain) {
    if (icon != null) {
        Icon(
            painterResource(icon),
            null,
            Modifier.padding(end = Dimens.spaceSm).size(IconSize.large)
        )
    }
    Text(stringResource(label))
}

/**
 * Show a chapter title and link to details for its work.
 *
 * @param state Work name and fallback chapter title.
 * @param chapter Visible chapter, or null before content loads.
 * @param links Actions to go back or open details for this work.
 */
@Composable
internal fun ReaderTopBar(
    state: ReaderState,
    chapter: ReadyChapter?,
    links: ReaderLinks
) = Row(
    Modifier.softBar(MomijiTheme.colors.page).fillMaxWidth()
        .statusBarsPadding().heightIn(min = PageSize.strip)
        .padding(end = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceXs),
    Alignment.CenterVertically
) {
    PageBack(links.onBack)
    val comic = chapter?.takeIf { it.hasComicPictures }
    val pages = comic?.comicPageCount?.let {
        pluralStringResource(R.plurals.comic_pages, it, it)
    }
    NovelLink(
        comic?.title ?: state.title,
        state.novelName,
        pages,
        links.onNovel
    )
}

@Composable
private fun NovelLink(
    chapter: String,
    novel: String,
    pages: String?,
    onClick: () -> Unit
) = PressRow(
    onClick,
    Modifier.clip(MomijiTheme.shapes.medium),
    PressRowLayout(PaddingValues(horizontal = Dimens.spaceSm)),
    RowPress(stringResource(R.string.open_novel))
) {
    val c = MomijiTheme.colors
    val style = MomijiTheme.text.label
    Column(Modifier.weight(1f)) {
        Text(
            novel,
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.name
        )
        Row {
            Text(
                chapter,
                Modifier.weight(1f, fill = false),
                color = c.textSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = style
            )
            if (pages != null) {
                Text(" · $pages", color = c.textSoft, style = style)
            }
        }
    }
    Icon(
        painterResource(R.drawable.solar_alt_arrow_right),
        null,
        Modifier.size(IconSize.medium).mirrorInRtl(),
        c.textSoft
    )
}
