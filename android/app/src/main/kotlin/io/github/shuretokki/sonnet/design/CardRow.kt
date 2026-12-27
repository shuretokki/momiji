package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

/**
 * Join a row to a shared card with rounded outer corners.
 *
 * @param first Whether to round top corners and draw a top edge.
 * @param last Whether to round bottom corners and close an outline.
 * @return Modifier that clips, fills, and outlines this row.
 */
@Composable
@ReadOnlyComposable
internal fun Modifier.cardRow(first: Boolean, last: Boolean): Modifier {
    val shape = SonnetTheme.shapes.large.rowShape(first, last)
    val c = SonnetTheme.colors
    val low = SolidColor(c.outline.bottom)
    // only a first row fades. Later rows continue its lower tone.
    val edge = if (first) c.edge else low
    return clip(shape).background(c.card)
        .rowRim(shape, edge, low, first, last)
}

private fun CornerBasedShape.rowShape(
    first: Boolean,
    last: Boolean
): CornerBasedShape {
    val zero = CornerSize(0.dp)
    return copy(
        topStart = if (first) topStart else zero,
        topEnd = if (first) topEnd else zero,
        bottomStart = if (last) bottomStart else zero,
        bottomEnd = if (last) bottomEnd else zero
    )
}

private fun Modifier.rowRim(
    shape: CornerBasedShape,
    edge: Brush,
    low: Brush,
    first: Boolean,
    last: Boolean
): Modifier = drawWithCache {
    val w = 1.dp.roundToPx().toFloat()
    val inset = w / 2
    val top = if (first) inset else -w
    val end = if (last) size.height - inset else size.height + w
    val rim = shape.createOutline(
        Size(size.width - w, end - top),
        layoutDirection,
        this
    )
    onDrawWithContent {
        drawContent()
        clipRect {
            translate(left = inset, top = top) {
                drawOutline(rim, edge, style = Stroke(w))
            }
            if (!last) {
                drawRect(
                    low,
                    topLeft = Offset(w, size.height - w),
                    size = Size(size.width - w - w, w)
                )
            }
        }
    }
}
