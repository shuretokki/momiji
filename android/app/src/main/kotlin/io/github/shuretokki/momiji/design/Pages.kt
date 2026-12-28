package io.github.shuretokki.momiji.design

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show a main tab with a title inside a single scrollable column.
 *
 * @param title String resource for this tab's heading.
 * @param modifier Layout for this page.
 * @param frame Bottom padding and repeat taps that return to top.
 * @param action Pinned control at top end, or null for no control.
 * @param content Sections that scroll below this heading.
 */
@Composable
internal fun MainPage(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    frame: TabFrame = TabFrame(),
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scroll = rememberScrollState()
    TabPage(
        remember(scroll) { scroll.tabScroll() },
        modifier,
        frame,
        action
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll)
                .padding(horizontal = Dimens.spaceMd)
                .padding(bottom = frame.bottomPadding + Dimens.spaceSm)
        ) {
            PageTop(stringResource(title))
            content()
        }
    }
}

/**
 * Show a scrolling subpage with a pinned Back button and title.
 *
 * @param title Heading that fades to a compact version on scroll.
 * @param onBack Action for Back.
 * @param content Sections that scroll below this heading.
 */
@Composable
internal fun SubPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val scroll = rememberScrollState()
    PinnedPage(
        title,
        onBack,
        { scroll.value.toFloat() }
    ) { top ->
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll)
                .padding(horizontal = Dimens.spaceMd)
                .padding(bottom = Dimens.spaceSm)
        ) {
            PageTitle(title, top)
            content()
        }
    }
}

/**
 * Explain why a page has no content and offer a next step.
 *
 * @param icon Drawable resource for a decorative icon.
 * @param title Short heading for this empty state.
 * @param note Explanation below this heading.
 * @param modifier Layout for this notice.
 * @param action Control below this note, or null for a notice alone.
 */
@Composable
fun EmptyNotice(
    @DrawableRes icon: Int,
    title: String,
    note: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    val colors = MomijiTheme.colors
    val text = MomijiTheme.text
    val shape = MomijiTheme.shapes.small
    Column(
        modifier.fillMaxWidth().padding(Dimens.spaceXl),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(76.dp).background(colors.card, shape)
                .outlined(shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(icon),
                null,
                Modifier.size(32.dp),
                colors.text
            )
        }
        Text(
            title,
            Modifier.padding(top = Dimens.spaceSm),
            color = colors.text,
            style = text.heading,
            textAlign = TextAlign.Center
        )
        Text(
            note,
            color = colors.textSoft,
            style = text.note,
            textAlign = TextAlign.Center
        )
        action?.invoke()
    }
}
