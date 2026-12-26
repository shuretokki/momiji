package io.github.shuretokki.sonnet.novel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import io.github.shuretokki.sonnet.design.pressArea
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.shared.Dimens

private val AUTHOR_BONE = 92.dp
private const val FACT_SEPARATOR = " · "
private val authorInset = PaddingValues(vertical = Dimens.spaceXs)

@Composable
internal fun ColumnScope.BannerText(
    state: NovelState,
    opening: Boolean,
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
    val fade = Modifier.reveal(opening, Reveal.Actions)
    AuthorAndFacts(state, onAuthor, fade)
}

/** Name an author, a status and a source, or hold their place. */
@Composable
internal fun AuthorAndFacts(
    state: NovelState,
    onAuthor: (String) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier, Arrangement.spacedBy(Dimens.spaceXs)) {
    if (state.waiting) {
        TextBone(
            SonnetTheme.text.name,
            Modifier.width(AUTHOR_BONE).pulse()
        )
    }
    state.novel?.author?.takeIf(String::isNotBlank)?.let {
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
    Facts(state)
}

@Composable
private fun Facts(state: NovelState, modifier: Modifier = Modifier) {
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

    fun line(rated: String?) =
        listOfNotNull(novel?.status, chapters, rated, state.sourceName)
            .filter(String::isNotBlank).joinToString(FACT_SEPARATOR)
    Text(
        line(stars),
        modifier.semantics { contentDescription = line(spoken) },
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
}
