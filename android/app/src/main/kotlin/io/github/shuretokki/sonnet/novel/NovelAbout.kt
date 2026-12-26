package io.github.shuretokki.sonnet.novel

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.focusRing
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.shared.Dimens

private const val SUMMARY_LINES = 3
private const val FADE_START = 0.25f
private const val TINT_ALPHA = 0.16f
private val TOGGLE_OVERLAP = (-12).dp

@Composable
internal fun About(novel: SourceNovel) = Column(
    Modifier.padding(vertical = Dimens.spaceSm),
    Arrangement.spacedBy(12.dp)
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val summary = novel.summary
    if (!summary.isNullOrBlank()) {
        Summary(summary, open) { open = !open }
    }
    Genres(novel, open)
}

@Composable
private fun Genres(novel: SourceNovel, open: Boolean) {
    val side = Modifier.padding(horizontal = Dimens.spaceMd)
    val gap = Arrangement.spacedBy(Dimens.spaceSm)
    if (open) {
        FlowRow(side, gap, gap) {
            for (genre in novel.genreNames()) Genre(genre)
        }
    } else {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).then(side),
            gap
        ) { for (genre in novel.genreNames()) Genre(genre) }
    }
}

@Composable
private fun Genre(name: String) {
    val shape = SonnetTheme.shapes.small
    Text(
        name,
        Modifier.background(SonnetTheme.colors.card, shape)
            .outlined(shape).padding(12.dp, 6.dp),
        color = SonnetTheme.colors.text,
        maxLines = 1,
        style = SonnetTheme.text.label
    )
}

@Composable
private fun Summary(text: String, open: Boolean, onToggle: () -> Unit) {
    var long by rememberSaveable { mutableStateOf(false) }
    val closed = long && !open
    Column(
        Modifier.fillMaxWidth().focusRing()
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = long,
                role = Role.Button,
                onClick = onToggle
            )
            .padding(horizontal = Dimens.spaceMd).animateContentSize(),
        Arrangement.spacedBy(if (closed) TOGGLE_OVERLAP else 12.dp),
        Alignment.CenterHorizontally
    ) {
        SummaryText(
            text,
            open,
            { long = true },
            if (closed) Modifier.fadeDown() else Modifier
        )
        if (long) Toggle(open)
    }
}

@Composable
private fun SummaryText(
    text: String,
    open: Boolean,
    onLong: () -> Unit,
    modifier: Modifier = Modifier
) = Text(
    text,
    modifier.fillMaxWidth(),
    color = SonnetTheme.colors.text,
    maxLines = if (open) Int.MAX_VALUE else SUMMARY_LINES,
    onTextLayout = { if (it.hasVisualOverflow) onLong() },
    style = SonnetTheme.text.body
)

/** Tinted, because grey capsules below it are genres. */
@Composable
private fun Toggle(open: Boolean) {
    val c = SonnetTheme.colors
    val fill = c.action.copy(alpha = TINT_ALPHA).compositeOver(c.page)
    Row(
        Modifier.background(fill, SonnetTheme.shapes.small)
            .padding(start = 14.dp, end = 10.dp).height(28.dp),
        Arrangement.spacedBy(Dimens.spaceXs),
        Alignment.CenterVertically
    ) {
        Text(
            stringResource(
                if (open) R.string.read_less else R.string.read_more
            ),
            color = c.action,
            style = SonnetTheme.text.label
        )
        Icon(
            painterResource(R.drawable.ph_caret_down),
            null,
            Modifier.size(13.dp).scale(1f, if (open) -1f else 1f),
            c.action
        )
    }
}

private fun Modifier.fadeDown() = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    drawRect(
        Brush.verticalGradient(
            FADE_START to Color.Black,
            1f to Color.Transparent
        ),
        blendMode = BlendMode.DstIn
    )
}
