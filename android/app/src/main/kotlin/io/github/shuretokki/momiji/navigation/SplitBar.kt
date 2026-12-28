package io.github.shuretokki.momiji.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.AnchoredMenu
import io.github.shuretokki.momiji.design.Hold
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.dockFadeSpring
import io.github.shuretokki.momiji.design.dockSpring
import io.github.shuretokki.momiji.design.momijiMotion
import io.github.shuretokki.momiji.design.pressFeedback
import io.github.shuretokki.momiji.design.pressQuiet
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.Cover
import io.github.shuretokki.momiji.source.CoverFace

private val COMPACT_WIDTH = 360.dp
private const val COMPACT_TEXT_SCALE = 1.30f
private val CONTINUE_COVER_SIZE = 44.dp
private val CONTINUE_INSET = 6.dp
private val MENU_COVER_WIDTH = 32.dp
private const val CONTINUE_TITLE_LIMIT = 5
private val CONTINUE_SLIDE_SPRING =
    momijiMotion.defaultSpatialSpec<IntOffset>()

/**
 * Center page tabs when a separate reading shortcut is unavailable.
 *
 * @param selected Active main tab.
 * @param onSelect Action for any tab press, including a repeat press.
 * @param reading Recent reading history, or null to show only tabs.
 * @param modifier Layout for this floating bar.
 */
@Composable
internal fun SplitBar(
    selected: NavKey,
    onSelect: (NavKey) -> Unit,
    reading: ContinueReading?,
    modifier: Modifier = Modifier
) = BoxWithConstraints(
    modifier.fillMaxWidth().dockFade().windowInsetsPadding(barInsets)
) {
    val show = reading != null && showContinue(
        selected,
        reading.homeCardVisible,
        reading.titles.isNotEmpty()
    )
    val bias by animateFloatAsState(if (show) -1f else 0f, dockSpring)
    val scale = MomijiTheme.text.scale * LocalDensity.current.fontScale
    val compact =
        maxWidth < COMPACT_WIDTH || scale >= COMPACT_TEXT_SCALE
    val room = maxWidth - SPLIT_TABS_WIDTH - Dimens.spaceSm * 3
    Box(Modifier.fillMaxWidth().padding(Dimens.spaceSm)) {
        SplitTabs(
            selected,
            onSelect,
            Modifier.align(BiasAlignment(bias, 0f))
        )
        if (reading != null) {
            SlidingContinue(
                reading,
                show,
                compact,
                Modifier.align(Alignment.CenterEnd)
                    .widthIn(max = room.coerceAtLeast(0.dp))
            )
        }
    }
}

@Composable
private fun SlidingContinue(
    reading: ContinueReading,
    show: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val edge: (Int) -> Int = { if (ltr) it else -it }
    AnimatedVisibility(
        show,
        modifier,
        enter = slideInHorizontally(CONTINUE_SLIDE_SPRING, edge) +
            fadeIn(dockFadeSpring),
        exit = slideOutHorizontally(CONTINUE_SLIDE_SPRING, edge) +
            fadeOut(dockFadeSpring)
    ) { ContinueCapsule(reading, compact) }
}

@Composable
private fun ContinueCapsule(
    reading: ContinueReading,
    compact: Boolean
) {
    val novel = reading.titles.firstOrNull() ?: return
    val label = stringResource(R.string.switch_title)
    AnchoredMenu(
        anchor = { open ->
            ContinueButton(novel, compact, Hold(label, open)) {
                reading.onRead(novel)
            }
        }
    ) { close ->
        reading.titles.forEach { title ->
            PressRow(onClick = {
                close()
                reading.onRead(title)
            }) {
                Cover(
                    title.cover.picture(title.key.source),
                    title.name,
                    Modifier.width(MENU_COVER_WIDTH),
                    face = CoverFace.Wordless
                )
                Column {
                    Text(
                        title.name,
                        style = MomijiTheme.text.name,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        title.place?.name.orEmpty(),
                        color = MomijiTheme.colors.textSoft,
                        style = MomijiTheme.text.note,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueButton(
    novel: NovelRecord,
    compact: Boolean,
    hold: Hold,
    onClick: () -> Unit
) {
    val colors = MomijiTheme.colors
    val shape = MomijiTheme.shapes.small
    val label = stringResource(R.string.resume_title, novel.name)
    Row(
        Modifier.heightIn(min = DOCK_HEIGHT).pressFeedback()
            .surface(shape, colors.hero)
            .semantics { contentDescription = label }
            .pressQuiet(shape, hold = hold, onClick = onClick)
            .padding(horizontal = CONTINUE_INSET),
        Arrangement.spacedBy(Dimens.spaceSm),
        Alignment.CenterVertically
    ) {
        ContinueCover(novel, compact)
        if (!compact) {
            Text(
                stringResource(R.string.resume),
                Modifier.padding(end = Dimens.spaceXs)
                    .clearAndSetSemantics { },
                color = colors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MomijiTheme.text.label
            )
        }
    }
}

@Composable
private fun ContinueCover(novel: NovelRecord, badge: Boolean) = Box {
    Box(
        Modifier.size(CONTINUE_COVER_SIZE).clip(CircleShape),
        Alignment.Center
    ) {
        Cover(
            novel.cover.picture(novel.key.source),
            novel.name,
            Modifier.wrapContentHeight(unbounded = true)
                .width(CONTINUE_COVER_SIZE),
            face = CoverFace.Wordless
        )
    }
    if (badge) {
        val c = MomijiTheme.colors
        Icon(
            painterResource(R.drawable.solar_play_fill),
            null,
            Modifier.align(Alignment.BottomEnd)
                .background(c.hero, CircleShape)
                .padding(Dimens.spaceXs).size(IconSize.small),
            tint = c.onHero
        )
    }
}

/**
 * Supply reading history for a shortcut and its menu.
 *
 * @property titles Up to five titles with reading places, newest first.
 * @property homeCardVisible Whether at least half of Home's card shows.
 * @property onRead Opens a title at its saved chapter and position.
 */
internal class ContinueReading(
    val titles: List<NovelRecord>,
    val homeCardVisible: Boolean,
    val onRead: (NovelRecord) -> Unit
)

/**
 * Decide when Home's card takes priority over a separate shortcut.
 *
 * @param selected Active main tab.
 * @param homeCardVisible Whether at least half of Home's card shows.
 * @param hasHistory Whether a saved reading place exists.
 * @return True with reading history when another tab is active or less
 *     than half of Home's Continue card is visible.
 */
internal fun showContinue(
    selected: NavKey,
    homeCardVisible: Boolean,
    hasHistory: Boolean
) = hasHistory && (selected != Home || !homeCardVisible)

/**
 * Pick up to five titles that have saved reading places.
 *
 * @return Reading history, newest first, or an empty list.
 */
internal fun NovelShelf.continueTitles() =
    history.take(CONTINUE_TITLE_LIMIT)
