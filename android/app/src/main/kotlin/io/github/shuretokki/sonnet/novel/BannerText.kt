package io.github.shuretokki.sonnet.novel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.TextBone
import io.github.shuretokki.sonnet.design.menuFadeSpring
import io.github.shuretokki.sonnet.design.pressArea
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Show a novel title over its cover and place author details below.
 *
 * @param state Novel title, author, and facts available for display.
 * @param opening Elapsed entrance time in milliseconds, or null for
 *     immediate display.
 * @param onAuthor Action that receives a tapped author's name.
 */
@Composable
internal fun ColumnScope.BannerText(
    state: NovelState,
    opening: (() -> Float)?,
    onAuthor: (String) -> Unit
) {
    val c = SonnetTheme.colors
    Text(
        state.title,
        Modifier.reveal(opening, Reveal.Title).semantics { heading() },
        color = c.text,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.display
    )
    val fade = Modifier.reveal(opening, Reveal.Facts)
    AuthorAndFacts(state, onAuthor, fade, fadeIn(menuFadeSpring))
}

private val AUTHOR_BONE = 92.dp
private val authorInset = PaddingValues(vertical = Dimens.spaceXs)

/**
 * Show a tappable author name and facts about a novel.
 *
 * Hold space for an author during loading. Omit a missing or blank
 * author name once loading ends. Show a chapter count only for a
 * nonempty list on a single page.
 *
 * @param state Novel details and loading state.
 * @param onAuthor Open novels by a selected author.
 * @param modifier Layout for both rows.
 * @param enter Transition for details that arrive after composition.
 */
@Composable
internal fun AuthorAndFacts(
    state: NovelState,
    onAuthor: (String) -> Unit,
    modifier: Modifier = Modifier,
    enter: EnterTransition = EnterTransition.None
) = Column(modifier, Arrangement.spacedBy(Dimens.spaceXs)) {
    if (state.waiting) {
        TextBone(
            SonnetTheme.text.name,
            Modifier.width(AUTHOR_BONE).pulse()
        )
    }
    val name = state.novel?.author?.takeIf(String::isNotBlank)
    AnimatedVisibility(
        name != null,
        enter = enter,
        exit = ExitTransition.None
    ) {
        name?.let {
            Text(
                it,
                Modifier.pressArea(
                    SonnetTheme.shapes.small,
                    authorInset
                ) { onAuthor(it) },
                color = SonnetTheme.colors.action,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = SonnetTheme.text.name
            )
        }
    }
    Facts(state, enter)
}

private const val FACT_SEPARATOR = " · "

@Composable
private fun Facts(state: NovelState, enter: EnterTransition) {
    val novel = state.novel
    val count = state.chapters.size
    val chapters = if (state.totalPages == 1 && count > 0) {
        pluralStringResource(R.plurals.chapters, count, count)
    } else {
        null
    }
    val rating = novel?.rating
    val stars = rating?.let { stringResource(R.string.stars, it) }
    val spoken = rating?.let { stringResource(R.string.rating, it) }

    fun line(status: String?, rated: String?) =
        listOfNotNull(status, chapters, rated, state.sourceName)
            .filter(String::isNotBlank).joinToString(FACT_SEPARATOR)
    AnimatedContent(
        targetState = novel != null,
        transitionSpec = {
            (enter togetherWith ExitTransition.None).using(null)
        },
        label = "Novel facts"
    ) { ready ->
        val shown = novel.takeIf { ready }
        val label = line(shown?.status, spoken.takeIf { ready })
        Text(
            line(shown?.status, stars.takeIf { ready }),
            Modifier.semantics { contentDescription = label },
            color = SonnetTheme.colors.textSoft,
            style = SonnetTheme.text.note
        )
    }
}
