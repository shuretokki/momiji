package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * Let group names jump to sections within one scrollable sheet.
 *
 * Scrolling also updates which group name appears active.
 *
 * @param tabs Group names in display order.
 * @param onGroupPick Runs when someone presses a group name, before
 *     scrolling to that group.
 * @param modifier Layout and drag behavior for group names.
 * @param content Rows for a zero-based group index in [tabs].
 */
@Composable
internal fun SheetGroups(
    tabs: Array<String>,
    onGroupPick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Int) -> Unit
) {
    val scroll = rememberScrollState()
    var starts by remember { mutableStateOf(emptyList<Int>()) }
    var jump by remember { mutableStateOf<SheetJump?>(null) }
    var active by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.value }.collect { top ->
            if (jump == null && starts.isNotEmpty()) {
                active = activeSheetGroup(starts, top, scroll.maxValue)
            }
        }
    }
    val pick = jump
    LaunchedEffect(pick) {
        if (pick == null) return@LaunchedEffect
        try {
            val top = snapshotFlow { starts.getOrNull(pick.index) }
                .filterNotNull().first()
            scroll.jumpToGroup(top)
        } finally {
            if (jump === pick) jump = null
        }
    }
    SheetWords(
        tabs,
        active,
        onPick = {
            onGroupPick()
            active = it
            jump = SheetJump(it)
        },
        modifier = modifier
    )
    SheetRows(tabs, scroll, { starts = it }, content)
}

private class SheetJump(val index: Int)

private suspend fun ScrollState.jumpToGroup(top: Int) {
    val pos = top.coerceAtMost(maxValue)
    if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) {
        val _ = scrollTo(pos)
    } else {
        animateScrollTo(pos, dockSpring)
    }
}

@Composable
private fun SheetWords(
    labels: Array<String>,
    active: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) = Row(
    modifier.fillMaxWidth().selectableGroup()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = Dimens.spaceMd),
    verticalAlignment = Alignment.CenterVertically
) {
    for ((idx, label) in labels.withIndex()) {
        SheetWord(label, idx == active) { onPick(idx) }
    }
}

@Composable
private fun SheetWord(
    label: String,
    active: Boolean,
    onPick: () -> Unit
) {
    val text = SonnetTheme.text
    val c = SonnetTheme.colors
    val haptic = LocalHapticFeedback.current
    val heavy = text.label.copy(fontWeight = text.heading.fontWeight)
    val shown = if (active) heavy else text.label
    val other = if (active) text.label else heavy
    val color = if (active) c.action else c.textSoft
    Box(
        Modifier.pressFeedback().focusRing().selectable(
            active,
            interactionSource = null,
            indication = null,
            role = Role.Tab
        ) {
            if (!active) {
                haptic.performHapticFeedback(
                    HapticFeedbackType.SegmentTick
                )
            }
            onPick()
        }.sizeIn(minWidth = RowSize.touch, minHeight = RowSize.touch)
            .padding(horizontal = Dimens.spaceXs),
        Alignment.Center
    ) {
        Box(Modifier.clearAndSetSemantics {}) {
            Text(label, color = Color.Transparent, style = other)
        }
        Text(label, color = color, style = shown)
    }
}

@Composable
private fun SheetRows(
    tabs: Array<String>,
    scroll: ScrollState,
    onGroupStarts: (List<Int>) -> Unit,
    content: @Composable (Int) -> Unit
) = Layout(
    content = {
        for ((idx, label) in tabs.withIndex()) {
            SettingGroup(
                label.takeUnless { idx == 0 },
                afterTitle = true
            ) { content(idx) }
        }
    },
    modifier = Modifier.fillMaxHeight().padding(top = Dimens.spaceSm)
        .verticalScroll(scroll)
        .padding(horizontal = Dimens.spaceMd)
) { items, c ->
    val gap = PageSize.section.roundToPx()
    val rows = items.map { it.measure(c.copy(minHeight = 0)) }
    val edges = rows.runningFold(0) { y, row -> y + row.height + gap }
    val starts = edges.dropLast(1)
    onGroupStarts(starts)
    val h = (edges.last() - gap).coerceAtLeast(0)
    // a jump to a penultimate group must stop before scroll end.
    val tail = starts.getOrNull(starts.lastIndex - 1)?.let {
        scroll.viewportSize + it + Dimens.spaceSm.roundToPx()
    } ?: 0
    layout(c.maxWidth, maxOf(h, tail)) {
        rows.forEachIndexed { idx, row ->
            row.placeRelative(0, starts[idx])
        }
    }
}

/**
 * Find which group starts at or before a sheet's scroll position.
 *
 * @param groupStarts Group start offsets in pixels, in display order.
 * @param scrollTop Scroll offset in pixels.
 * @param scrollLimit Maximum scroll offset in pixels.
 * @return Zero-based index, or zero before any group starts. At or
 *     past a positive scroll limit, use its last group if available.
 */
internal fun activeSheetGroup(
    groupStarts: List<Int>,
    scrollTop: Int,
    scrollLimit: Int
): Int = if (scrollLimit > 0 && scrollTop >= scrollLimit) {
    groupStarts.lastIndex.coerceAtLeast(0)
} else {
    groupStarts.indexOfLast { it <= scrollTop }.coerceAtLeast(0)
}
