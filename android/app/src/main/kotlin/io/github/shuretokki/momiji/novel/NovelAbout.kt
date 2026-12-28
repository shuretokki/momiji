package io.github.shuretokki.momiji.novel

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.Fade
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.TurnCaret
import io.github.shuretokki.momiji.design.foldHeight
import io.github.shuretokki.momiji.design.foldProgress
import io.github.shuretokki.momiji.design.pressQuiet
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.plugin.SourceNovel
import io.github.shuretokki.momiji.shared.Dimens
import kotlin.math.roundToInt

/**
 * Show genres below a summary that expands when too long to preview.
 *
 * Skip a blank or missing summary. Genres wrap when a summary opens.
 *
 * @param novel Novel whose summary and genre names appear here.
 */
@Composable
internal fun About(novel: SourceNovel) = Column(
    Modifier.padding(vertical = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceTile)
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val fold = foldProgress(open)
    val summary = novel.summary
    if (!summary.isNullOrBlank()) {
        Summary(summary, open, fold) { open = !open }
    }
    Genres(novel, open, fold)
}

private const val SUMMARY_LINES = 3

@Composable
private fun Summary(
    text: String,
    open: Boolean,
    fold: () -> Float,
    onToggle: () -> Unit
) {
    var long by rememberSaveable { mutableStateOf(false) }
    var shortPx by remember { mutableIntStateOf(Int.MAX_VALUE) }
    val mod = if (long) Modifier.fadeDown(fold) else Modifier
    Column(
        Modifier.fillMaxWidth()
            .pressQuiet(enabled = long, onClick = onToggle)
            .padding(horizontal = Dimens.spaceMd),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text,
            mod.foldHeight({ shortPx }, fold).fillMaxWidth(),
            color = MomijiTheme.colors.text,
            onTextLayout = {
                val extra = it.lineCount > SUMMARY_LINES
                long = extra
                shortPx = if (extra) {
                    it.getLineBottom(SUMMARY_LINES - 1).roundToInt()
                } else {
                    it.size.height
                }
            },
            style = MomijiTheme.text.body
        )
        if (long) Toggle(open, Modifier.toggleGap(fold))
    }
}

private const val FADE_START = 0.25f

private fun Modifier.fadeDown(fold: () -> Float) = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    drawRect(
        Brush.verticalGradient(
            FADE_START to Color.Black,
            1f to Color.Black.copy(alpha = fold().coerceIn(0f, 1f))
        ),
        blendMode = BlendMode.DstIn
    )
}

private val TOGGLE_OVERLAP = -Dimens.spaceTile
private val TOGGLE_HEIGHT = 28.dp

/**
 * Expand or shorten a summary.
 *
 * Its tint sets it apart from grey genre capsules below.
 *
 * @param open Whether to show Read less and point its caret up.
 * @param modifier Layout for this control.
 */
@Composable
private fun Toggle(open: Boolean, modifier: Modifier = Modifier) {
    val c = MomijiTheme.colors
    val fill = c.action.copy(alpha = Fade.TINT).compositeOver(c.page)
    Row(
        modifier.background(fill, MomijiTheme.shapes.small)
            .padding(start = Dimens.spaceTile, end = Dimens.spaceSm)
            .heightIn(min = TOGGLE_HEIGHT),
        Arrangement.spacedBy(Dimens.spaceXs),
        Alignment.CenterVertically
    ) {
        Text(
            stringResource(
                if (open) R.string.read_less else R.string.read_more
            ),
            color = c.action,
            style = MomijiTheme.text.label
        )
        TurnCaret(open, Modifier.size(IconSize.small), c.action)
    }
}

private fun Modifier.toggleGap(fold: () -> Float) =
    layout { measurable, limits ->
        val part = measurable.measure(limits)
        val open = Dimens.spaceTile.roundToPx()
        val gap = lerp(TOGGLE_OVERLAP.roundToPx(), open, fold())
        layout(part.width, part.height + gap) { part.place(0, gap) }
    }

@Composable
private fun Genres(
    novel: SourceNovel,
    open: Boolean,
    fold: () -> Float
) {
    val side = Modifier.padding(horizontal = Dimens.spaceMd)
    val gap = Arrangement.spacedBy(Dimens.spaceSm)
    var rowPx by remember { mutableIntStateOf(Int.MAX_VALUE) }
    val moving by remember(fold) { derivedStateOf { fold() > 0f } }
    val mod = Modifier.onSizeChanged { rowPx = it.height }
    if (open || moving) {
        FlowRow(side.foldHeight({ rowPx }, fold), gap, gap) {
            for (genre in novel.genreNames()) Genre(genre, mod)
        }
    } else {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).then(side),
            gap
        ) { for (genre in novel.genreNames()) Genre(genre, mod) }
    }
}

@Composable
private fun Genre(name: String, modifier: Modifier = Modifier) {
    val shape = MomijiTheme.shapes.small
    Text(
        name,
        modifier.surface(shape, MomijiTheme.colors.card)
            .padding(Dimens.spaceTile, Dimens.spaceXs),
        color = MomijiTheme.colors.text,
        maxLines = 1,
        style = MomijiTheme.text.label
    )
}
