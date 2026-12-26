package io.github.shuretokki.sonnet.novel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.QuietButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

private val BUTTON_HEIGHT = 48.dp
private val ICON_BUTTON_WIDTH = 56.dp
private const val FACT_SEPARATOR = " · "

@Composable
internal fun ColumnScope.BannerText(
    state: NovelState,
    opening: Boolean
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
    state.novel?.author?.takeIf(String::isNotBlank)?.let {
        Text(
            it,
            fade,
            color = c.action,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.body
        )
    }
    Facts(state, fade)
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

@Composable
internal fun BannerButtons(
    state: NovelState,
    callbacks: NovelCallbacks,
    opening: Boolean
) = Row(
    Modifier.reveal(opening, Reveal.Actions)
        .padding(vertical = Dimens.spaceXs),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    ReadButton(state, callbacks)
    SaveButton(state, callbacks.onSave)
    state.website?.let { website ->
        val browser = LocalUriHandler.current
        IconCapsule(
            R.drawable.ph_globe,
            stringResource(R.string.website)
        ) { browser.openUri(website) }
    }
}

@Composable
private fun SaveButton(state: NovelState, onSave: () -> Unit) {
    if (state.novel == null && state.record == null) return
    val saved = state.record?.saved == true
    val icon = if (saved) {
        R.drawable.ph_bookmark_simple_fill
    } else {
        R.drawable.ph_bookmark_simple
    }
    val label = if (saved) R.string.unsave else R.string.save
    IconCapsule(icon, stringResource(label), onSave)
}

@Composable
private fun ReadButton(state: NovelState, callbacks: NovelCallbacks) {
    val place = state.record?.place
    val first = state.firstChapter
    if (place == null && first == null) return
    Button(
        {
            if (place != null) {
                callbacks.onContinue(place)
            } else if (first != null) {
                callbacks.onRead(first)
            }
        },
        Modifier.heightIn(min = BUTTON_HEIGHT),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        Icon(
            painterResource(R.drawable.ph_play_fill),
            null,
            Modifier.size(16.dp)
        )
        Text(
            stringResource(
                if (place == null) R.string.read else R.string.resume
            ),
            Modifier.padding(start = Dimens.spaceSm)
        )
    }
}

@Composable
private fun IconCapsule(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit
) = QuietButton(
    onClick,
    Modifier.sizeIn(ICON_BUTTON_WIDTH, BUTTON_HEIGHT)
) { Icon(painterResource(icon), label, Modifier.size(20.dp)) }
