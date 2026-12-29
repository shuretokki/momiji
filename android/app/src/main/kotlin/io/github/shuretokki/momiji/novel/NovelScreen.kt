package io.github.shuretokki.momiji.novel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListScope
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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.chapters.ChapterBones
import io.github.shuretokki.momiji.chapters.ChapterLinks
import io.github.shuretokki.momiji.chapters.ChapterPages
import io.github.shuretokki.momiji.chapters.NovelChapterHeading
import io.github.shuretokki.momiji.chapters.NovelChapters
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.pulse
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.source.LoadState
import io.github.shuretokki.momiji.source.ProblemNotice

/**
 * Show novel details above searchable, paged chapter links.
 *
 * Use route details while source details load. Show a chapter count
 * only when a nonempty chapter list fits on one page.
 *
 * @param state Route, source details, chapters, and reading history.
 * @param actions Actions for loading a page or answering host requests.
 * @param callbacks Actions for navigation, reading, and saving.
 * @param modifier Layout for this full-size page.
 */
@Composable
internal fun NovelScreen(
    state: NovelState,
    actions: NovelActions,
    callbacks: NovelCallbacks,
    modifier: Modifier = Modifier
) = Box(modifier.fillMaxSize()) {
    val count = state.chapters.size
    val total = state.totalPages
    val enter = rememberNovelReveal(state.route.fromHomeCover)
    val cover = state.route.cover ?: state.cover
    NovelBackdrop(cover.picture(state.route.source), enter)
    val title = if (total == 1 && count > 0) {
        pluralStringResource(R.plurals.chapters, count, count)
    } else {
        stringResource(R.string.chapters_title)
    }
    val coverText = remember { mutableIntStateOf(0) }
    val height = { coverText.intValue }
    val resize = { px: Int -> coverText.intValue = px }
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
            coverText,
            fromHomeCover = state.route.fromHomeCover
        ),
        callbacks.onRead,
        callbacks.onBack
    ) {
        item { NovelBanner(state, callbacks, height, resize, enter) }
        val mod = Modifier.reveal(enter, Reveal.Details)
        novelDetails(state, actions, mod)
    }
}

private const val NOVEL_HEADER_COUNT = 4

private const val BACKDROP_DECODE_SIZE_PX = 32
private const val BACKDROP_BLUR_DP = 32
private const val BACKDROP_ALPHA = 0.35f

@Composable
private fun NovelBackdrop(
    picture: SourcePicture?,
    opening: (() -> Float)?
) {
    if (picture == null) return
    val ctx = LocalContext.current
    val req = remember(ctx, picture) {
        ImageRequest.Builder(ctx).data(picture)
            .size(BACKDROP_DECODE_SIZE_PX)
            .memoryCacheKey("backdrop:${picture.cacheKey()}").build()
    }
    val page = MomijiTheme.colors.page
    val brush = Brush.verticalGradient(
        listOf(page.copy(alpha = 0f), page)
    )
    Box(
        Modifier.fillMaxSize().alpha(BACKDROP_ALPHA)
            .reveal(opening, Reveal.Backdrop)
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

private fun LazyListScope.novelDetails(
    state: NovelState,
    actions: NovelActions,
    modifier: Modifier
) {
    item {
        AnimatedVisibility(
            state.novel != null,
            modifier,
            enter = fadeIn(menuFadeSpring),
            exit = ExitTransition.None
        ) {
            state.novel?.let { About(it) }
        }
    }
    item { Loading(state, actions, modifier) }
    item {
        Box(modifier) {
            ChapterPages(
                state.page,
                state.totalPages,
                actions::selectPage
            )
        }
    }
}

/**
 * Reserve space while novel details load or offer a way to retry.
 *
 * Omit summary placeholders when novel details are present. Leave
 * this area empty after a successful load.
 *
 * @param state Novel details and their load status.
 * @param actions Actions to retry or answer a request for host access.
 * @param modifier Layout for placeholders or an inline notice.
 * @param chapters Whether to reserve space for a chapter list.
 */
@Composable
internal fun Loading(
    state: NovelState,
    actions: NovelActions,
    modifier: Modifier = Modifier,
    chapters: Boolean = true
) {
    val note = stringResource(R.string.novel_waiting)
    when (val load = state.load) {
        LoadState.Loading -> Column(
            modifier.pulse().semantics { contentDescription = note }
        ) {
            if (state.novel == null) AboutBones()
            if (chapters) ChapterBones()
        }

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            actions::retry,
            actions::answerHosts,
            modifier
        )

        is LoadState.Ready -> Unit
    }
}

internal class NovelCallbacks(
    val onBack: () -> Unit,
    val onRead: (ChapterLink) -> Unit,
    val onContinue: (ReadingPlace) -> Unit,
    val onSave: () -> Unit,
    val onAuthor: (String) -> Unit
)
