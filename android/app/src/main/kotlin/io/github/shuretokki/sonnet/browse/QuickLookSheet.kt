package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.Cover
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.ProblemNotice
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickLookSheet(
    quickLook: QuickLook,
    state: SourceState,
    actions: SourceActions,
    onOpen: (NovelLink) -> Unit
) = ModalBottomSheet(actions::closeQuickLook) {
    val link = quickLook.link
    val novel = (quickLook.load as? LoadState.Ready)?.value
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .padding(Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceMd)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.spaceMd)
        ) {
            Cover(
                link.cover.picture(state.sourceKey),
                link.name,
                Modifier.width(96.dp)
            )
            Facts(link, novel)
        }
        Button(
            {
                actions.closeQuickLook()
                onOpen(link)
            },
            Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.open_novel)) }
        Details(quickLook, state.sourceName, actions)
    }
}

@Composable
private fun Details(
    quickLook: QuickLook,
    sourceName: String,
    actions: SourceActions
) = when (val load = quickLook.load) {
    LoadState.Loading -> LinearProgressIndicator(
        Modifier.fillMaxWidth()
    )

    is LoadState.Failed -> ProblemNotice(
        load.error,
        sourceName,
        { actions.openQuickLook(quickLook.link) },
        { allowed ->
            val request = load.error as? HostApprovalNeeded
            if (request != null) actions.answerHosts(request, allowed)
        }
    )

    is LoadState.Ready -> Summary(load.value)
}

@Composable
private fun Facts(link: NovelLink, novel: SourceNovel?) = Column(
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)
) {
    Text(
        link.name,
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.heading
    )
    if (novel == null) return@Column
    val facts = listOf(novel.author, novel.status, chapterCount(novel))
    for (fact in facts.filterNotNull().filter(String::isNotBlank)) {
        Text(
            fact,
            color = SonnetTheme.colors.textSoft,
            style = SonnetTheme.text.note
        )
    }
}

@Composable
@ReadOnlyComposable
private fun chapterCount(novel: SourceNovel): String? {
    val count = novel.chapters.size
    val paged = (novel.totalPages ?: 1) > 1
    if (count == 0 || paged) return null
    return pluralStringResource(R.plurals.chapters, count, count)
}

@Composable
private fun Summary(novel: SourceNovel) = Column(
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
) {
    for (text in listOf(novel.genres, novel.summary)) {
        if (!text.isNullOrBlank()) {
            Text(
                text,
                color = SonnetTheme.colors.textSoft,
                style = SonnetTheme.text.note
            )
        }
    }
}
