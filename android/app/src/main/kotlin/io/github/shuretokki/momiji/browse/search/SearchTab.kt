package io.github.shuretokki.momiji.browse.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.PageTop
import io.github.shuretokki.momiji.design.SearchField
import io.github.shuretokki.momiji.design.SettingsGear
import io.github.shuretokki.momiji.design.TabFrame
import io.github.shuretokki.momiji.design.TabPage
import io.github.shuretokki.momiji.design.TabScroll
import io.github.shuretokki.momiji.design.headerOffset
import io.github.shuretokki.momiji.library.hasBothKinds
import io.github.shuretokki.momiji.library.rememberCoverOrigin
import io.github.shuretokki.momiji.library.rememberKindChoice
import io.github.shuretokki.momiji.shared.Dimens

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
    SearchInputEffects(field, actions)
    val term = field.text.toString().trim()
    val origin = rememberCoverOrigin()
    val focus = LocalFocusManager.current
    val choice = rememberKindChoice(state.shelf.hasBothKinds)
    val shown = remember(state.remote, state.shelf, choice?.picked) {
        state.remote.filterByKind(state.shelf, choice?.picked)
    }
    SearchList(frame, actions.onBack != null, callbacks.onSettings, {
        val label = stringResource(R.string.search_novels)
        SearchField(field, label, it) {
            actions.onSubmit(field.text.toString())
        }
    }) {
        if (term.isEmpty()) {
            recentRows(state.recent, actions.onEditRecent) {
                focus.clearFocus()
                field.setTextAndPlaceCursorAtEnd(it)
                actions.onSubmit(it)
            }
        } else {
            val tab = state.copy(remote = shown)
            searchRows(term, tab, callbacks, origin, choice)
        }
    }
    if (term == state.remote.term) SearchStatus(state.remote, shown)
}

@Composable
private fun SearchInputEffects(
    field: TextFieldState,
    actions: SearchActions
) {
    val onEdit by rememberUpdatedState(actions.onEdit)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { onEdit(it) }
    }
    actions.onBack?.let { back ->
        BackHandler {
            if (field.text.isEmpty()) back() else field.clearText()
        }
    }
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
