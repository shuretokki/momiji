package io.github.shuretokki.sonnet.novel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.shared.Dimens

private const val SUMMARY_LINES = 4
private const val TEXT_BACKING_ALPHA = 0.88f
private const val STATUS_BAR_ALPHA = 0.6f

@Composable
internal fun NovelBanner(
    state: NovelState,
    onRead: (ChapterLink) -> Unit
) = Box(Modifier.fillMaxWidth().heightIn(min = 500.dp)) {
    val page = SonnetTheme.colors.page
    val clear = page.copy(alpha = 0f)
    val backing = page.copy(alpha = TEXT_BACKING_ALPHA)
    AsyncImage(
        state.cover,
        contentDescription = null,
        Modifier.matchParentSize(),
        alignment = Alignment.TopCenter,
        contentScale = ContentScale.Crop
    )
    Fade(page.copy(alpha = STATUS_BAR_ALPHA), clear)
    Column(Modifier.align(Alignment.BottomStart)) {
        Fade(clear, backing)
        Column(
            Modifier.fillMaxWidth().background(
                Brush.verticalGradient(listOf(backing, page))
            ).padding(horizontal = Dimens.spaceMd),
            Arrangement.spacedBy(Dimens.spaceXs)
        ) {
            BannerText(state)
            BannerButtons(state, onRead)
        }
    }
}

@Composable
private fun Fade(top: Color, bottom: Color) = Box(
    Modifier.fillMaxWidth().height(120.dp)
        .background(Brush.verticalGradient(listOf(top, bottom)))
)

@Composable
private fun ColumnScope.BannerText(state: NovelState) {
    val novel = state.novel
    Text(
        state.title,
        Modifier.semantics { heading() },
        color = SonnetTheme.colors.text,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.title
    )
    val status = novel?.status.orEmpty()
    val source = if (status.isBlank()) {
        state.sourceName
    } else {
        stringResource(
            R.string.status_on_source,
            status,
            state.sourceName
        )
    }
    val rating = novel?.rating?.let {
        stringResource(R.string.rating, it)
    }
    val lines = listOfNotNull(novel?.author, source, rating)
    for (line in lines.filter(String::isNotBlank)) {
        Text(
            line,
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.note
        )
    }
}

@Composable
private fun BannerButtons(
    state: NovelState,
    onRead: (ChapterLink) -> Unit
) = Row(
    Modifier.fillMaxWidth().padding(vertical = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    val first = state.firstChapter
    if (first != null) {
        Button({ onRead(first) }, Modifier.weight(1f)) {
            Icon(
                painterResource(R.drawable.ph_play_fill),
                null,
                Modifier.size(18.dp)
            )
            Text(
                stringResource(R.string.read),
                Modifier.padding(start = Dimens.spaceSm)
            )
        }
    }
    val website = state.website
    if (website != null) {
        val browser = LocalUriHandler.current
        OutlinedButton(
            { browser.openUri(website) },
            Modifier.weight(1f)
        ) {
            Icon(
                painterResource(R.drawable.ph_globe),
                null,
                Modifier.size(18.dp)
            )
            Text(
                stringResource(R.string.website),
                Modifier.padding(start = Dimens.spaceSm)
            )
        }
    }
}

@Composable
internal fun About(novel: SourceNovel) = Column(
    Modifier.padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    val summary = novel.summary
    if (!summary.isNullOrBlank()) Summary(summary)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        for (genre in novel.genreNames()) {
            val shape = SonnetTheme.shapes.small
            Text(
                genre,
                Modifier.background(SonnetTheme.colors.card, shape)
                    .outlined(shape).padding(12.dp, 6.dp),
                color = SonnetTheme.colors.text,
                style = SonnetTheme.text.label
            )
        }
    }
}

@Composable
private fun Summary(text: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    var long by rememberSaveable { mutableStateOf(false) }
    Text(
        text,
        color = SonnetTheme.colors.text,
        maxLines = if (open) Int.MAX_VALUE else SUMMARY_LINES,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (it.hasVisualOverflow) long = true },
        style = SonnetTheme.text.body
    )
    if (long) {
        val label = if (open) R.string.show_less else R.string.show_more
        TextButton({ open = !open }) { Text(stringResource(label)) }
    }
}
