package io.github.shuretokki.sonnet.design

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
import io.github.shuretokki.sonnet.shared.Dimens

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

/** Show a page that opens from another, with a way back. */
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

@Composable
fun EmptyNotice(
    @DrawableRes icon: Int,
    title: String,
    note: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    val colors = SonnetTheme.colors
    val text = SonnetTheme.text
    val shape = SonnetTheme.shapes.small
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
