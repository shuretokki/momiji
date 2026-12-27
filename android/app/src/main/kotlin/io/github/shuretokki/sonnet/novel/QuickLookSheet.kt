package io.github.shuretokki.sonnet.novel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ActionRow
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.CoverSize
import io.github.shuretokki.sonnet.design.SonnetSheet
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.design.pressQuiet
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.source.Cover

/**
 * Show what a novel is about without leaving a page.
 *
 * @param state Novel details, loading state, and reading history.
 * @param actions Actions to retry loading or answer host requests.
 * @param callbacks Actions for closing, reading, saving, and opening
 *     an author's novels.
 * @param onHide Action to hide a novel from Home, or null to omit
 *     this option.
 * @param onOpen Action that opens its full page.
 */
@Composable
internal fun QuickLookSheet(
    state: NovelState,
    actions: NovelActions,
    callbacks: NovelCallbacks,
    onHide: (() -> Unit)? = null,
    onOpen: () -> Unit
) = SonnetSheet(callbacks.onBack) { end ->
    Column(
        Modifier.weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
    ) {
        Heading(state, { end { callbacks.onAuthor(it) } }) {
            end(onOpen)
        }
        state.novel?.let { About(it) }
        Loading(state, actions, chapters = false)
        if (onHide != null) {
            ActionRow(
                R.drawable.ph_minus,
                stringResource(R.string.not_interested),
                { end(onHide) }
            )
        }
    }
    BannerButtons(
        state,
        NovelCallbacks(
            onBack = callbacks.onBack,
            onRead = { end { callbacks.onRead(it) } },
            onContinue = { end { callbacks.onContinue(it) } },
            onSave = callbacks.onSave,
            onAuthor = callbacks.onAuthor
        ),
        Modifier.fillMaxWidth().padding(horizontal = Dimens.spaceMd)
            .padding(bottom = Dimens.spaceSm).navigationBarsPadding(),
        ButtonSize.Large
    )
}

@Composable
private fun Heading(
    state: NovelState,
    onAuthor: (String) -> Unit,
    onOpen: () -> Unit
) = Row(
    Modifier.fillMaxWidth().pressQuiet(onClick = onOpen).pressFeedback()
        .padding(Dimens.spaceMd, Dimens.spaceXs),
    Arrangement.spacedBy(Dimens.spaceTile)
) {
    Cover(
        state.cover.picture(state.route.source),
        state.title,
        Modifier.width(CoverSize.sheet)
    )
    Column(
        Modifier.weight(1f),
        Arrangement.spacedBy(Dimens.spaceXs)
    ) {
        Text(
            state.title,
            Modifier.semantics { heading() },
            color = SonnetTheme.colors.text,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.heading
        )
        AuthorAndFacts(state, onAuthor)
    }
}
