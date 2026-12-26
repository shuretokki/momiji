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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.Cover
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.design.pressQuiet
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Show what a novel is about without leaving a page.
 *
 * @param state Novel that a person held.
 * @param actions Ways to load it again.
 * @param callbacks Buttons. Back closes this sheet.
 * @param onOpen Action that opens its full page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickLookSheet(
    state: NovelState,
    actions: NovelActions,
    callbacks: NovelCallbacks,
    onOpen: () -> Unit
) = ModalBottomSheet(
    callbacks.onBack,
    sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    Column(
        Modifier.weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
    ) {
        Heading(state, onOpen)
        state.novel?.let { About(it) }
        Loading(state, actions, chapters = false)
    }
    BannerButtons(
        state,
        callbacks,
        Modifier.fillMaxWidth().padding(horizontal = Dimens.spaceMd)
            .padding(bottom = Dimens.spaceSm).navigationBarsPadding(),
        ButtonSize.Large
    )
}

@Composable
private fun Heading(state: NovelState, onOpen: () -> Unit) = Row(
    Modifier.fillMaxWidth().pressQuiet(onClick = onOpen).pressFeedback()
        .padding(Dimens.spaceMd, Dimens.spaceXs),
    Arrangement.spacedBy(14.dp)
) {
    Cover(
        state.cover.picture(state.route.source),
        state.title,
        Modifier.width(92.dp)
    )
    Column(
        Modifier.weight(1f),
        Arrangement.spacedBy(Dimens.spaceXs)
    ) {
        Text(
            state.title,
            color = SonnetTheme.colors.text,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.heading
        )
        AuthorAndFacts(state)
    }
}
