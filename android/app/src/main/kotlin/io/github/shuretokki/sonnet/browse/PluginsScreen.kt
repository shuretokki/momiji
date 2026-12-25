package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EntryField
import io.github.shuretokki.sonnet.design.PageHeader
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun PluginsScreen(
    state: PluginsState,
    actions: PluginActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) = LazyColumn(
    modifier.fillMaxSize().safeDrawingPadding(),
    contentPadding = PaddingValues(Dimens.spaceMd, Dimens.spaceSm),
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
) {
    item {
        PageHeader(stringResource(R.string.plugins)) {
            SonnetIconButton(
                R.drawable.ph_arrow_left,
                stringResource(R.string.back),
                onBack,
                mirrorInRtl = true
            )
        }
    }
    item { AddList(actions::addList) }
    item { StatusLine(state.status) }
    items(state.lists) { url ->
        Line(url, note = null) {
            TextButton({ actions.removeList(url) }) {
                Text(stringResource(R.string.remove))
            }
        }
    }
    installed(state, actions)
    available(state, actions)
}

private fun LazyListScope.installed(
    state: PluginsState,
    actions: PluginActions
) {
    if (state.installed.isEmpty()) return
    item { Section(stringResource(R.string.plugins_installed)) }
    items(
        state.installed,
        { "installed ${it.plugin.listUrl} ${it.plugin.id}" }
    ) { row -> Installed(row, actions) }
}

private fun LazyListScope.available(
    state: PluginsState,
    actions: PluginActions
) {
    if (state.languages.isEmpty()) return
    item { Section(stringResource(R.string.plugins_available)) }
    item { PluginSearchField(state.search, actions::search) }
    item { Languages(state, actions::search) }
    items(
        state.available,
        { "available ${it.key.listUrl} ${it.key.id}" }
    ) { entry ->
        Line(entry.plugin.name, entry.plugin.lang) {
            Button(
                { actions.install(entry) },
                enabled = !state.status.busy
            ) { Text(stringResource(R.string.install)) }
        }
    }
}

private val PluginRow.updateLabel
    get() = if (hasUpdate) R.string.update else R.string.check_code

@Composable
private fun Installed(row: PluginRow, actions: PluginActions) = Column {
    val plugin = row.plugin
    Line(plugin.name, "${plugin.lang} ${plugin.current.version}") {
        TextButton({ actions.uninstall(plugin) }) {
            Text(stringResource(R.string.uninstall))
        }
    }
    Row {
        if (row.latest != null) {
            TextButton({ actions.update(row.latest) }) {
                Text(stringResource(row.updateLabel))
            }
        }
        if (plugin.previous != null) {
            TextButton({ actions.goBack(plugin) }) {
                Text(stringResource(R.string.previous_version))
            }
        }
    }
}

@Composable
private fun AddList(onAdd: (String) -> Unit) {
    val field = rememberTextFieldState()
    val add = {
        onAdd(field.text.toString())
        field.clearText()
    }
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)) {
        EntryField(
            field,
            stringResource(R.string.plugins_address),
            onDone = add
        )
        Text(
            stringResource(R.string.plugins_address_note),
            color = SonnetTheme.colors.textSoft,
            style = SonnetTheme.text.note
        )
        Button(add, enabled = field.text.isNotBlank()) {
            Text(stringResource(R.string.plugins_add_list))
        }
    }
}

@Composable
private fun StatusLine(status: PluginStatus) {
    if (status.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    val notice = status.notice ?: return
    Text(
        stringResource(notice.text),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.body
    )
}

@Composable
private fun PluginSearchField(
    search: PluginSearch,
    onSearch: (PluginSearch) -> Unit
) {
    val field = rememberTextFieldState(search.term)
    val current = rememberUpdatedState(search)
    val send = rememberUpdatedState(onSearch)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect {
            send.value(current.value.copy(term = it))
        }
    }
    EntryField(field, stringResource(R.string.plugins_search))
}

@Composable
private fun Languages(
    state: PluginsState,
    onSearch: (PluginSearch) -> Unit
) = LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(listOf(null) + state.languages) { lang ->
        FilterChip(
            lang == state.search.language,
            { onSearch(state.search.copy(language = lang)) },
            { Text(lang ?: stringResource(R.string.all_languages)) }
        )
    }
}

@Composable
private fun Section(title: String) = Text(
    title,
    Modifier.semantics { heading() },
    color = SonnetTheme.colors.text,
    style = SonnetTheme.text.heading
)

@Composable
private fun Line(
    title: String,
    note: String?,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    Column(Modifier.weight(1f)) {
        Text(
            title,
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.body
        )
        if (note != null) {
            Text(
                note,
                color = SonnetTheme.colors.textSoft,
                style = SonnetTheme.text.note
            )
        }
    }
    action()
}
