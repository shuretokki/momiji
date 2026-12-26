package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
fun MainPage(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val edges = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    Column(
        modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(edges))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spaceMd)
            .padding(bottom = bottomPadding + Dimens.spaceSm)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PageHeader(stringResource(title), Modifier.weight(1f))
            action()
        }
        content()
    }
}

/** Show a page that opens from another, with a way back. */
@Composable
internal fun SubPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) = Column(
    modifier.fillMaxSize().safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(Dimens.spaceMd, Dimens.spaceSm)
) {
    PageHeader(title) {
        SonnetIconButton(
            R.drawable.ph_arrow_left,
            stringResource(R.string.back),
            onBack,
            mirrorInRtl = true
        )
    }
    content()
}

@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    style: TextStyle = SonnetTheme.text.title,
    navigation: @Composable (() -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = Dimens.spaceSm),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        navigation?.invoke()
        Text(
            title,
            Modifier.weight(1f).semantics { heading() },
            color = SonnetTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = style
        )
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
