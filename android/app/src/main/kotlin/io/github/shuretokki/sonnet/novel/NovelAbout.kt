package io.github.shuretokki.sonnet.novel

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.shared.Dimens

private const val SUMMARY_LINES = 3
private val FADE_WIDTH = 48.dp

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
    val more = remember { mutableIntStateOf(0) }
    val closed = long && !open
    Box(
        Modifier.fillMaxWidth()
            .clickable(long, role = Role.Button, onClick = onToggle)
            .padding(horizontal = Dimens.spaceMd).animateContentSize()
    ) {
        SummaryText(
            text,
            open,
            { long = true },
            if (closed) Modifier.fadeLastLine(more) else Modifier
        )
        if (closed) {
            Toggle(
                R.string.read_more,
                Modifier.align(Alignment.BottomEnd)
                    .onSizeChanged { more.intValue = it.width }
            )
        }
    }
}

@Composable
private fun SummaryText(
    text: String,
    open: Boolean,
    onLong: () -> Unit,
    modifier: Modifier = Modifier
) = Column {
    var long by remember { mutableStateOf(false) }
    Text(
        text,
        modifier,
        color = SonnetTheme.colors.text,
        maxLines = if (open) Int.MAX_VALUE else SUMMARY_LINES,
        onTextLayout = {
            if (it.hasVisualOverflow) {
                long = true
                onLong()
            }
        },
        style = SonnetTheme.text.body
    )
    if (open && long) {
        Toggle(
            R.string.read_less,
            Modifier.padding(top = Dimens.spaceSm)
        )
    }
}

@Composable
private fun Toggle(
    @StringRes label: Int,
    modifier: Modifier = Modifier
) = Text(
    stringResource(label),
    modifier,
    color = SonnetTheme.colors.action,
    fontWeight = FontWeight.Medium,
    style = SonnetTheme.text.body
)

/** Fade the end of a last line, to leave room for a label. */
private fun Modifier.fadeLastLine(labelWidth: IntState) =
    graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }.drawWithContent {
        drawContent()
        val line = size.height / SUMMARY_LINES
        val span = labelWidth.intValue + FADE_WIDTH.toPx()
        val solid = labelWidth.intValue / span
        scale(
            if (layoutDirection == LayoutDirection.Rtl) -1f else 1f,
            1f
        ) {
            drawRect(
                Brush.horizontalGradient(
                    0f to Color.Transparent,
                    1f - solid to Color.Black,
                    startX = size.width - span,
                    endX = size.width
                ),
                Offset(size.width - span, size.height - line),
                Size(span, line),
                blendMode = BlendMode.DstOut
            )
        }
    }
