package io.github.shuretokki.sonnet.novel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.shared.Dimens

private const val SUMMARY_LINES = 4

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
        TextButton(
            { open = !open },
            contentPadding = PaddingValues()
        ) { Text(stringResource(label)) }
    }
}
