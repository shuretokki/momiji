package io.github.shuretokki.momiji.novel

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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.TextBone
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.pressArea
import io.github.shuretokki.momiji.design.pulse
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.LabeledName
import io.github.shuretokki.momiji.source.TitleLabelPlace
import io.github.shuretokki.momiji.source.titleLabels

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
    LabeledName(
        state.title,
        titleLabels(state.kind, TitleLabelPlace.DetailHeading),
        MomijiTheme.text.display,
        maxLines = 4,
        modifier = Modifier.reveal(opening, Reveal.Title)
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
            MomijiTheme.text.name,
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
                    MomijiTheme.shapes.small,
                    authorInset
                ) { onAuthor(it) },
                color = MomijiTheme.colors.action,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MomijiTheme.text.name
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
            color = MomijiTheme.colors.textSoft,
            style = MomijiTheme.text.note
        )
    }
}
