package io.github.shuretokki.sonnet.novel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.chapters.ChapterLinks
import io.github.shuretokki.sonnet.chapters.NovelChapterHeading
import io.github.shuretokki.sonnet.chapters.NovelChapters
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.PageChip
import io.github.shuretokki.sonnet.design.ProblemNotice
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.SourcePicture
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun NovelScreen(
    state: NovelState,
    actions: NovelActions,
    callbacks: NovelCallbacks,
    modifier: Modifier = Modifier
) = Box(modifier.fillMaxSize()) {
    val count = state.chapters.size
    val total = state.totalPages
    val enter = novelOpening()
    val cover = state.route.cover ?: state.cover
    NovelBackdrop(cover.picture(state.route.source), enter)
    val title = if (total == 1 && count > 0) {
        pluralStringResource(R.plurals.chapters, count, count)
    } else {
        stringResource(R.string.chapters_title)
    }
    val coverText = remember { mutableIntStateOf(0) }
    val record = state.record
    NovelChapters(
        ChapterLinks(
            state.chapters,
            record?.finished.orEmpty(),
            record?.place?.takeUnless { it.sample }?.path
        ),
        NovelChapterHeading(
            state.title,
            state.novel?.author.orEmpty(),
            title.takeIf { state.novel != null },
            NOVEL_HEADER_COUNT,
            showEmpty = state.load is LoadState.Ready,
            coverText
        ),
        callbacks.onRead,
        callbacks.onBack
    ) {
        item { NovelBanner(state, callbacks, coverText, enter) }
        item {
            AnimatedVisibility(state.novel != null, enter = fadeIn()) {
                state.novel?.let { About(it) }
            }
        }
        item { Loading(state, actions, enter) }
        item { ChapterPages(state.page, total, actions::selectPage) }
    }
}

internal class NovelCallbacks(
    val onBack: () -> Unit,
    val onRead: (ChapterLink) -> Unit,
    val onContinue: (ReadingPlace) -> Unit,
    val onSave: () -> Unit,
    val onAuthor: (String) -> Unit
)

private const val NOVEL_HEADER_COUNT = 4
private const val BACKDROP_DECODE_SIZE_PX = 32
private const val BACKDROP_BLUR_DP = 32
private const val BACKDROP_ALPHA = 0.35f

@Composable
private fun NovelBackdrop(picture: SourcePicture?, opening: Boolean) {
    if (picture == null) return
    val ctx = LocalContext.current
    val req = remember(ctx, picture) {
        ImageRequest.Builder(ctx).data(picture)
            .size(BACKDROP_DECODE_SIZE_PX)
            .memoryCacheKey("backdrop:${picture.cacheKey()}").build()
    }
    val page = SonnetTheme.colors.page
    val brush = Brush.verticalGradient(
        listOf(page.copy(alpha = 0f), page)
    )
    Box(
        Modifier.fillMaxSize().alpha(BACKDROP_ALPHA)
            .reveal(opening, Reveal.Backdrop, rise = false)
    ) {
        AsyncImage(
            req,
            contentDescription = null,
            Modifier.matchParentSize().blur(BACKDROP_BLUR_DP.dp),
            contentScale = ContentScale.Crop
        )
        Box(Modifier.matchParentSize().background(brush))
    }
}

@Composable
internal fun Loading(
    state: NovelState,
    actions: NovelActions,
    opening: Boolean = false,
    chapters: Boolean = true
) {
    val note = stringResource(R.string.novel_waiting)
    when (val load = state.load) {
        LoadState.Loading -> Column(
            Modifier.reveal(opening, Reveal.Actions).pulse()
                .semantics { contentDescription = note }
        ) {
            if (state.novel == null) AboutBones()
            if (chapters) ChapterBones()
        }

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            actions::retry,
            actions::answerHosts
        )

        is LoadState.Ready -> Unit
    }
}

@Composable
internal fun ChapterPages(
    selectedPage: Int,
    totalPages: Int,
    onSelect: (Int) -> Unit
) {
    if (totalPages == 1) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.spaceMd),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        items(totalPages) { index ->
            val page = index + 1
            PageChip(
                stringResource(R.string.chapter_page, page),
                page == selectedPage
            ) { onSelect(page) }
        }
    }
}
