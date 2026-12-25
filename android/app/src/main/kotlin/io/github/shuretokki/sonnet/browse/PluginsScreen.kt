package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.health.CheckButton
import io.github.shuretokki.sonnet.browse.health.CheckProgress
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.PageHeader
import io.github.shuretokki.sonnet.design.QuietButton
import io.github.shuretokki.sonnet.design.SearchField
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun PluginsScreen(
    state: PluginsState,
    actions: PluginActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var show by remember { mutableStateOf(false) }
    val open = { show = true }
    LazyColumn(
        modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(Dimens.spaceMd, Dimens.spaceSm)
    ) {
        item { PluginsHeader(onBack, open) }
        if (!show) item { StatusLine(state.status) }
        installed(state, actions)
        if (state.lists.isEmpty()) {
            item {
                EmptyNotice(
                    R.drawable.ph_plus,
                    stringResource(R.string.plugins_no_lists),
                    stringResource(R.string.plugins_address_note)
                ) {
                    Button(open) {
                        Text(stringResource(R.string.plugins_add_list))
                    }
                }
            }
        }
        available(state, actions)
    }
    if (show) PluginListsSheet(state, actions) { show = false }
}

@Composable
private fun PluginsHeader(onBack: () -> Unit, onAdd: () -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically
) {
    PageHeader(stringResource(R.string.plugins), Modifier.weight(1f)) {
        SonnetIconButton(
            R.drawable.ph_arrow_left,
            stringResource(R.string.back),
            onBack,
            mirrorInRtl = true
        )
    }
    SonnetIconButton(
        R.drawable.ph_plus,
        stringResource(R.string.plugins_add_list),
        onAdd
    )
}

private fun LazyListScope.installed(
    state: PluginsState,
    actions: PluginActions
) {
    if (state.installed.isEmpty()) return
    item {
        Section(stringResource(R.string.plugins_installed)) {
            CheckButton(
                state.status,
                R.string.health_check_all,
                { actions.check(state.installed.map { it.plugin }) },
                actions::cancelCheck
            )
        }
        CheckProgress(state.status)
    }
    val key: (Int, PluginRow) -> String = { _, row ->
        "installed ${row.plugin.listUrl} ${row.plugin.id}"
    }
    itemsIndexed(state.installed, key) { i, row ->
        InstalledPluginRow(
            row,
            actions,
            Modifier.pluginCardRow(
                first = i == 0,
                last = i == state.installed.lastIndex
            )
        )
    }
}

private fun LazyListScope.available(
    state: PluginsState,
    actions: PluginActions
) {
    if (state.languageCounts.isEmpty()) return
    item { Section(stringResource(R.string.plugins_available)) }
    item { PluginSearchField(state.search, actions::search) }
    item { LanguageFilter(state, actions::search) }
    val key: (Int, PluginEntry) -> String = { _, entry ->
        "available ${entry.key.listUrl} ${entry.key.id}"
    }
    itemsIndexed(state.available, key) { i, entry ->
        PluginLine(
            entry.plugin.name,
            { PluginLanguage(entry.plugin.lang) },
            entry.plugin.iconUrl,
            Modifier.pluginCardRow(
                first = i == 0,
                last = i == state.available.lastIndex
            )
        ) {
            if (entry.key in state.status.installing) {
                CircularProgressIndicator(
                    Modifier.padding(horizontal = Dimens.spaceMd)
                        .size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                QuietButton({ actions.install(entry) }) {
                    Text(stringResource(R.string.install))
                }
            }
        }
    }
}

@Composable
private fun PluginSearchField(
    search: PluginSearch,
    onSearch: (PluginSearch) -> Unit
) {
    val field = rememberTextFieldState(search.term)
    val query = rememberUpdatedState(search)
    val send = rememberUpdatedState(onSearch)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { term ->
            send.value(query.value.copy(term = term))
        }
    }
    SearchField(field, stringResource(R.string.plugins_search))
}

@Composable
private fun Section(
    title: String,
    action: @Composable () -> Unit = {}
) = Row(
    Modifier.padding(top = Dimens.spaceMd).heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        title,
        Modifier.weight(1f).semantics { heading() },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.heading
    )
    action()
}
