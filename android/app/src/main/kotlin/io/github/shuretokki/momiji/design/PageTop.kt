package io.github.shuretokki.momiji.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.shared.Dimens

private val TITLE_TOP = 20.dp
private val TITLE_BOTTOM = 14.dp
private val WELCOME_GAP = 12.dp

/**
 * Start a main tab with room for a button, then its title.
 *
 * @param title Visible and accessible heading for this tab.
 * @param modifier Layout for this strip and heading.
 */
@Composable
internal fun PageTop(title: String, modifier: Modifier = Modifier) =
    Column(
        modifier
    ) {
        TopStrip()
        PageTitle(title)
    }

/**
 * Start Home with our mark, then a small greeting.
 *
 * @param greeting Visible and accessible heading for Home.
 * @param note Supporting text, or null for a greeting alone.
 * @param modifier Layout for this mark and greeting.
 */
@Composable
internal fun WelcomeTop(
    greeting: String,
    note: String?,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val c = MomijiTheme.colors
    val text = MomijiTheme.text
    TopStrip(navigation = { WelcomeMark(c.text) })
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

/**
 * Show a large title that scrolls away with its page.
 *
 * @param title Heading that wraps and truncates when space runs out.
 * @param modifier Layout for this heading and icon.
 * @param icon Content before this heading, or null for text alone.
 */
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
        color = MomijiTheme.colors.text,
        style = MomijiTheme.text.page,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Pin Back and a compact heading above a scrolling page.
 *
 * @param title Name shown beside Back once a large title is gone.
 * @param onBack Action for Back.
 * @param scrollOffset Distance in pixels, from `headerOffset` for a
 *     lazy list.
 * @param action Button at strip end, or null to leave that end empty.
 * @param content Scrolling content. Pass its modifier to [PageTitle]
 *     at page start to leave room below pinned controls.
 */
@Composable
internal fun PinnedPage(
    title: String,
    onBack: () -> Unit,
    scrollOffset: () -> Float,
    action: (@Composable () -> Unit)? = null,
    content: @Composable (Modifier) -> Unit
) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    val edges = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    val titleHeight = remember { mutableIntStateOf(0) }
    Box(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(edges))
    ) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(top)) {
            content(
                Modifier.padding(top = PageSize.strip)
                    .scrollingTitle(scrollOffset) {
                        titleHeight.intValue = it
                    }
            )
        }
        TopStrip(
            Modifier.topBarShade(scrollOffset).windowInsetsPadding(top)
                .padding(horizontal = Dimens.spaceMd),
            action,
            navigation = { BackButton(onBack) }
        ) {
            SmallTitle(title, { titleHeight.intValue }, scrollOffset)
        }
    }
}

private fun Modifier.scrollingTitle(
    pos: () -> Float,
    save: (Int) -> Unit
) = clearAndSetSemantics {}
    .onSizeChanged { save(it.height) }
    .graphicsLayer {
        val end = titleEnd(size.height.toInt())
        val height = end - TITLE_TOP.toPx()
        alpha = ((end - pos()) / height).coerceIn(0f, 1f)
    }

@Composable
private fun SmallTitle(
    title: String,
    titleHeight: () -> Int,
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
            val past = scrollOffset() - titleEnd(titleHeight())
            alpha = (past / Dimens.spaceSm.toPx()).coerceIn(0f, 1f)
        },
        color = MomijiTheme.colors.text,
        style = MomijiTheme.text.name.copy(
            fontWeight = FontWeight.SemiBold
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Find where a large heading fades out, before its bottom gap ends.
 *
 * @param titleHeight Measured heading height including gaps, in pixels.
 * @return Scroll offset in pixels where this heading becomes invisible.
 */
private fun Density.titleEnd(titleHeight: Int) =
    titleHeight - TITLE_BOTTOM.toPx()

@Composable
private fun TopStrip(
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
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

/**
 * Show Back at one place on each page that draws its own bar.
 *
 * @param onBack Action for Back.
 * @param modifier Layout for this button strip.
 */
@Composable
internal fun PageBack(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) = Box(
    modifier.padding(start = Dimens.spaceMd).height(PageSize.strip),
    Alignment.Center
) { BackButton(onBack, Modifier.size(PageSize.button)) }

@Composable
private fun BackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    MomijiIconButton(
        R.drawable.solar_arrow_left,
        stringResource(R.string.back),
        onBack,
        modifier,
        mirrorInRtl = true
    )
}
