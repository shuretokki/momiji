package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.shuretokki.sonnet.design.SonnetTheme
import kotlin.math.roundToInt

private const val CAP_LINES = 2
private const val CAPITAL_HEIGHT_EM = 0.71f
private val CAP_GAP = 6.dp

/**
 * Show a paragraph whose first letter spans two lines.
 *
 * A paragraph on one line keeps an ordinary letter.
 *
 * @param text Paragraph that starts with a letter.
 * @param style Style of ordinary text, with its line height in em.
 */
@Composable
internal fun DropCap(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier
) = BoxWithConstraints(
    modifier.clearAndSetSemantics { this.text = text }
) {
    val measurer = rememberTextMeasurer()
    val width = constraints.maxWidth
    val scale = 1 + style.lineHeight.value / CAPITAL_HEIGHT_EM
    val capStyle = style.copy(
        color = SonnetTheme.colors.action,
        fontSize = style.fontSize * scale,
        lineHeight = 1.em
    )
    val gap = with(LocalDensity.current) { CAP_GAP.roundToPx() }
    val page = remember(text, style, width) {
        val cap = measurer.measure(text.subSequence(0, 1), capStyle)
        val room = (width - cap.size.width - gap).coerceAtLeast(1)
        measurer.measure(
            text.subSequence(1, text.length),
            style,
            constraints = Constraints(maxWidth = room)
        )
    }
    if (page.lineCount < CAP_LINES) {
        Text(text, style = style)
    } else {
        DroppedText(text, page, style, capStyle)
    }
}

/**
 * Lay out a large letter, lines beside it and lines below.
 *
 * @param page Text after its first letter, at a width beside it.
 */
@Composable
private fun DroppedText(
    text: AnnotatedString,
    page: TextLayoutResult,
    style: TextStyle,
    capStyle: TextStyle
) = Column {
    val cut = page.getLineEnd(CAP_LINES - 1) + 1
    Row {
        Text(
            text.subSequence(0, 1),
            Modifier.dropped(page),
            style = capStyle
        )
        Text(
            text.subSequence(1, cut),
            style = style.trim(LineHeightStyle.Trim.FirstLineTop)
        )
    }
    if (cut < text.length) {
        Text(
            text.subSequence(cut, text.length),
            style = style.trim(LineHeightStyle.Trim.LastLineBottom)
        )
    }
}

/** Stand a letter on a last line that it spans. */
private fun Modifier.dropped(page: TextLayoutResult) =
    layout { measurable, limits ->
        val letter = measurable.measure(limits)
        val floor = page.getLineBaseline(CAP_LINES - 1).roundToInt()
        layout(letter.width + CAP_GAP.roundToPx(), 0) {
            letter.placeRelative(0, floor - letter[FirstBaseline])
        }
    }

private fun TextStyle.trim(trim: LineHeightStyle.Trim) = copy(
    lineHeightStyle =
        LineHeightStyle(LineHeightStyle.Alignment.Center, trim)
)
