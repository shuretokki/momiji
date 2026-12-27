package io.github.shuretokki.sonnet.browse.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.PageTop
import io.github.shuretokki.sonnet.design.SearchField
import io.github.shuretokki.sonnet.design.SettingsGear
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.TabFrame
import io.github.shuretokki.sonnet.design.TabPage
import io.github.shuretokki.sonnet.design.TabScroll
import io.github.shuretokki.sonnet.design.headerOffset
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.library.CoverOrigin
import io.github.shuretokki.sonnet.library.NovelRow
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.library.rememberCoverOrigin
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.source.FirstStep

/**
 * Show recent searches, library matches and submitted source results.
 *
 * When a back action is present, Back clears typed text first.
 *
 * @param state Source results, library, history and setup state.
 * @param callbacks Actions that open novels, sources and other pages.
 * @param actions Actions for query edits, submission, history and Back.
 * @param frame Bottom padding and repeat taps for this tab.
 */
@Composable
internal fun SearchScreen(
    state: SearchTabState,
    callbacks: SearchCallbacks,
    actions: SearchActions,
    frame: TabFrame
) {
    val field = rememberTextFieldState(state.remote.term)
    val onEdit by rememberUpdatedState(actions.onEdit)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { onEdit(it) }
    }
    actions.onBack?.let { back ->
        BackHandler {
            if (field.text.isEmpty()) back() else field.clearText()
        }
    }
    val term = field.text.toString().trim()
    val origin = rememberCoverOrigin()
    val focus = LocalFocusManager.current
    SearchList(
        frame,
        actions.onBack != null,
        callbacks.onSettings,
        field = { mod ->
            val label = stringResource(R.string.search_novels)
            SearchField(field, label, mod) {
                actions.onSubmit(field.text.toString())
            }
        }
    ) {
        searchRows(term, state, callbacks, origin) {
            recentRows(state.recent, actions.onEditRecent) {
                focus.clearFocus()
                field.setTextAndPlaceCursorAtEnd(it)
                actions.onSubmit(it)
            }
        }
    }
    if (term == state.remote.term) SearchStatus(state.remote)
}

@Composable
private fun SearchList(
    frame: TabFrame,
    active: Boolean,
    onSettings: () -> Unit,
    field: @Composable (Modifier) -> Unit,
    rows: LazyListScope.() -> Unit
) {
    val focus = remember { FocusRequester() }
    val list = rememberLazyListState()
    val ime = LocalSoftwareKeyboardController.current
    val scroll = remember(list, focus, ime, active) {
        TabScroll(list::headerOffset) {
            list.animateScrollToItem(0)
            if (active && focus.requestFocus()) ime?.show()
        }
    }
    TabPage(
        scroll,
        frame = frame,
        action = { SettingsGear(onSettings) }
    ) {
        LazyColumn(
            Modifier.fillMaxSize().imePadding(),
            list,
            PaddingValues(bottom = frame.bottomPadding + Dimens.spaceSm)
        ) {
            item {
                Column(
                    Modifier.padding(horizontal = Dimens.spaceMd)
                        .padding(bottom = Dimens.spaceSm)
                ) {
                    PageTop(stringResource(R.string.search))
                    field(Modifier.focusRequester(focus))
                }
            }
            rows()
        }
    }
}

private const val LIBRARY_ORIGIN = "library"

private fun LazyListScope.searchRows(
    term: String,
    state: SearchTabState,
    callbacks: SearchCallbacks,
    origin: CoverOrigin,
    recent: LazyListScope.() -> Unit
) {
    if (term.isEmpty()) {
        recent()
        return
    }
    val novels = state.shelf.matches(term)
    if (novels.isNotEmpty()) {
        item { SearchHeading(R.string.search_library) }
        keyedItems(novels, { it.key.toString() }) {
            NovelRow(
                it,
                callbacks.shelf,
                shares = origin.isFrom(LIBRARY_ORIGIN)
            ) {
                origin.set(LIBRARY_ORIGIN)
                callbacks.shelf.onNovel(it.page())
            }
        }
    }
    if (term != state.remote.term) return
    val step = state.step
    if (novels.isEmpty() && step != null) {
        item { EmptySearch(step, callbacks.onPlugins) }
    } else {
        sourceResults(state.remote, callbacks, origin)
    }
}

@Composable
private fun EmptySearch(step: FirstStep, onPlugins: () -> Unit) =
    EmptyNotice(
        R.drawable.ph_magnifying_glass,
        stringResource(R.string.search_empty),
        stringResource(step.note)
    ) {
        SonnetButton(stringResource(step.action), onPlugins)
    }
