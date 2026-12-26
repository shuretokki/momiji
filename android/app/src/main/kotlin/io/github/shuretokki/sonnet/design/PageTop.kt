package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens

private val TITLE_TOP = 20.dp
private val TITLE_BOTTOM = 14.dp
private val WELCOME_GAP = 12.dp
private val MARK_SIZE = 36.dp

internal fun LazyListState.headerOffset() =
    headerOffset(firstVisibleItemIndex, firstVisibleItemScrollOffset)

internal fun LazyGridState.headerOffset() =
    headerOffset(firstVisibleItemIndex, firstVisibleItemScrollOffset)

private fun headerOffset(index: Int, offset: Int) =
    if (index == 0) offset.toFloat() else Float.POSITIVE_INFINITY

/** Start a main tab with room for a button, then its title. */
@Composable
internal fun PageTop(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) = Column(modifier) {
    TopStrip(action)
    PageTitle(title)
}

/** Start Home with our mark, then a small greeting. */
@Composable
internal fun WelcomeTop(
    greeting: String,
    note: String?,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) = Column(modifier) {
    val c = SonnetTheme.colors
    val text = SonnetTheme.text
    TopStrip(action, navigation = {
        Icon(
            painterResource(R.drawable.sonnet_mark),
            null,
            Modifier.size(MARK_SIZE),
            c.text
        )
    })
    Column(Modifier.padding(vertical = WELCOME_GAP)) {
        Text(
            greeting,
            Modifier.semantics { heading() },
            color = c.text,
            style = text.welcome
        )
        note?.let { Text(it, color = c.textSoft, style = text.note) }
    }
}

/** Show a large title that scrolls away with its page. */
@Composable
internal fun PageTitle(
    title: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) = Row(
    modifier.fillMaxWidth()
        .padding(top = TITLE_TOP, bottom = TITLE_BOTTOM),
    Arrangement.spacedBy(Dimens.spaceTile)
) {
    icon?.invoke()
    Text(
        title,
        Modifier.weight(1f).semantics { heading() },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.page,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Keep Back in place while a page scrolls below it.
 *
 * @param title Name shown beside Back once a large title is gone.
 * @param onBack Action for Back.
 * @param scrollOffset Distance in pixels, from `headerOffset` for a
 *   lazy list.
 * @param action Optional button at strip end.
 * @param content Scrolling content. Pass its modifier to [PageTitle].
 */
@Composable
internal fun PinnedPage(
    title: String,
    onBack: () -> Unit,
    scrollOffset: () -> Float,
    action: (@Composable () -> Unit)? = null,
    content: @Composable (Modifier) -> Unit
) = Column(Modifier.fillMaxSize().safeDrawingPadding()) {
    val titleHeight = remember { mutableIntStateOf(0) }
    TopStrip(
        action,
        Modifier.padding(horizontal = Dimens.spaceMd),
        navigation = {
            SonnetIconButton(
                R.drawable.ph_arrow_left,
                stringResource(R.string.back),
                onBack,
                mirrorInRtl = true
            )
        }
    ) { SmallTitle(title, titleHeight, scrollOffset) }
    Box(Modifier.weight(1f).softTopEdge(scrollOffset)) {
        content(
            // one title speaks for both, and it never scrolls away.
            Modifier.clearAndSetSemantics {}
                .onSizeChanged { titleHeight.intValue = it.height }
                .graphicsLayer {
                    val end = titleEnd(titleHeight)
                    val height = end - TITLE_TOP.toPx()
                    alpha = ((end - scrollOffset()) / height)
                        .coerceIn(0f, 1f)
                }
        )
    }
}

@Composable
private fun SmallTitle(
    title: String,
    titleHeight: IntState,
    scrollOffset: () -> Float
) = Box(
    Modifier.padding(horizontal = PageSize.strip).semantics {
        heading()
        contentDescription = title
    }
) {
    Text(
        title,
        Modifier.clearAndSetSemantics {}.graphicsLayer {
            val past = scrollOffset() - titleEnd(titleHeight)
            alpha = (past / Dimens.spaceSm.toPx()).coerceIn(0f, 1f)
        },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.name.copy(
            fontWeight = FontWeight.SemiBold
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** Scroll distance that hides a large title. */
private fun Density.titleEnd(titleHeight: IntState) =
    titleHeight.intValue - TITLE_BOTTOM.toPx()

@Composable
private fun TopStrip(
    action: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    navigation: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null
) = Box(
    modifier.fillMaxWidth().height(PageSize.strip),
    contentAlignment = Alignment.Center
) {
    if (navigation != null) {
        Box(
            Modifier.align(Alignment.CenterStart)
                .size(PageSize.button),
            Alignment.CenterStart
        ) { navigation() }
    }
    title?.invoke()
    if (action != null) {
        Box(
            Modifier.align(Alignment.CenterEnd)
                .height(PageSize.button)
        ) { action() }
    }
}

/** Fade content out where it slides below a strip. */
@Composable
private fun Modifier.softTopEdge(scrollOffset: () -> Float): Modifier {
    val page = SonnetTheme.colors.page
    return drawWithCache {
        val edge = Size(size.width, Dimens.spaceSm.toPx())
        val fade = Brush.verticalGradient(
            listOf(page, page.copy(alpha = 0f)),
            endY = edge.height
        )
        onDrawWithContent {
            drawContent()
            if (scrollOffset() > 0f) drawRect(fade, size = edge)
        }
    }
}
