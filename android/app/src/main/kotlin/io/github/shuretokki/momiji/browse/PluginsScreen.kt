package io.github.shuretokki.momiji.browse

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiIconButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.PageTitle
import io.github.shuretokki.momiji.design.PinnedPage
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.SearchField
import io.github.shuretokki.momiji.design.Spinner
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.design.headerOffset
import io.github.shuretokki.momiji.design.keyedItemsIndexed
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.menuSpring
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.shared.Dimens

/**
 * List installed and available plugins with list and detail controls.
 *
 * @param state Plugin rows, language filters and operation status.
 * @param actions Actions for managing and checking plugins.
 * @param onBack Action that leaves plugin management.
 * @param onBrowse Action that opens an installed source for browsing.
 */
@Composable
internal fun PluginsScreen(
    state: PluginsState,
    actions: PluginActions,
    onBack: () -> Unit,
    onBrowse: (InstalledPlugin) -> Unit
) {
    var show by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<PluginRow?>(null) }
    val open = { show = true }
    val list = rememberLazyListState()
    val title = stringResource(R.string.plugins)
    PinnedPage(
        title,
        onBack,
        { list.headerOffset() },
        action = { AddList(open) }
    ) { top ->
        LazyColumn(
            Modifier.fillMaxSize(),
            list,
            PaddingValues(
                start = Dimens.spaceMd,
                end = Dimens.spaceMd,
                bottom = Dimens.spaceSm
            )
        ) {
            item { PageTitle(title, top) }
            if (!show) item { StatusLine(state.status) }
            pluginRows(state, actions, onBrowse, open) { details = it }
        }
    }
    if (show) PluginListsSheet(state, actions) { show = false }
    details?.let { saved ->
        val row = state.installed.find {
            it.plugin.source == saved.plugin.source
        } ?: saved
        PluginDetailsSheet(row, actions) { details = null }
    }
}

@Composable
private fun AddList(onAdd: () -> Unit) = MomijiIconButton(
    R.drawable.solar_add,
    stringResource(R.string.plugins_add_list),
    onAdd
)

private fun LazyListScope.pluginRows(
    state: PluginsState,
    actions: PluginActions,
    onBrowse: (InstalledPlugin) -> Unit,
    open: () -> Unit,
    onDetails: (PluginRow) -> Unit
) {
    // a first source needs a way on. Later ones do not.
    item("browse-first") {
        FoldRow(state.installed.singleOrNull()?.plugin) {
            BrowseFirst(it, onBrowse)
        }
    }
    installed(state, actions, onDetails)
    if (state.lists.isEmpty()) {
        item {
            EmptyNotice(
                R.drawable.solar_add,
                stringResource(R.string.plugins_no_lists),
                stringResource(R.string.plugins_address_note)
            ) {
                MomijiButton(
                    stringResource(R.string.plugins_add_list),
                    open
                )
            }
        }
    }
    available(state, actions)
}

@Composable
private fun BrowseFirst(
    plugin: InstalledPlugin,
    onBrowse: (InstalledPlugin) -> Unit
) = MomijiButton(
    stringResource(R.string.browse_source, plugin.name),
    { onBrowse(plugin) },
    Modifier.padding(top = Dimens.spaceMd).fillMaxWidth()
)

private fun LazyListScope.installed(
    state: PluginsState,
    actions: PluginActions,
    onDetails: (PluginRow) -> Unit
) {
    if (state.installed.isEmpty()) return
    item {
        Section(stringResource(R.string.plugins_installed), 0.dp) {
            CheckButton(
                state.status,
                R.string.health_check_all,
                { actions.check(state.installed.map { it.plugin }) },
                actions::cancelCheck
            )
        }
        CheckProgress(state.status)
    }
    keyedItemsIndexed(
        state.installed,
        { _, row -> "installed ${row.plugin.listUrl} ${row.plugin.id}" }
    ) { i, row ->
        InstalledPluginRow(
            row,
            actions,
            Modifier.animateItem().cardRow(
                first = i == 0,
                last = i == state.installed.lastIndex
            )
        ) { onDetails(row) }
    }
}

@Composable
private fun Section(
    title: String,
    gap: Dp = PageSize.shelf,
    action: @Composable () -> Unit
) = Row(
    Modifier.padding(top = gap).heightIn(
        min = RowSize.touch
    ),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        title,
        Modifier.weight(1f).semantics { heading() },
        color = MomijiTheme.colors.text,
        style = MomijiTheme.text.heading
    )
    action()
}

private fun LazyListScope.available(
    state: PluginsState,
    actions: PluginActions
) {
    if (state.languageCounts.isEmpty()) return
    item {
        Section(stringResource(R.string.plugins_available)) {
            LanguageMenu(state, actions::search)
        }
    }
    item {
        PluginSearchField(state.search, actions::search)
        Spacer(Modifier.size(Dimens.spaceSm))
    }
    keyedItemsIndexed(
        state.available,
        { _, entry -> "available ${entry.key.listUrl} ${entry.key.id}" }
    ) { i, entry ->
        PluginLine(
            entry.plugin.name,
            { PluginLanguage(entry.plugin.lang) },
            entry.plugin.iconUrl,
            Modifier.animateItem().cardRow(
                first = i == 0,
                last = i == state.available.lastIndex
            )
        ) {
            InstallControl(state.status, entry) {
                actions.install(entry)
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
private fun InstallControl(
    status: PluginStatus,
    entry: PluginEntry,
    onInstall: () -> Unit
) = when (entry.key) {
    in status.installing -> Spinner(
        Modifier.padding(horizontal = Dimens.spaceMd)
    )

    in status.justInstalled -> InstalledMark()

    else -> MomijiButton(
        stringResource(R.string.install),
        onInstall,
        look = ButtonLook.Quiet,
        size = ButtonSize.Compact
    )
}

@Composable
private fun InstalledMark() {
    val haptics = LocalHapticFeedback.current
    val shown = remember { MutableTransitionState(false) }
    SideEffect(shown) {
        shown.targetState = true
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    AnimatedVisibility(
        shown,
        enter = fadeIn(menuFadeSpring) + scaleIn(menuSpring)
    ) {
        Icon(
            painterResource(R.drawable.solar_check_circle),
            stringResource(R.string.plugins_installed),
            Modifier.padding(horizontal = Dimens.spaceMd).size(
                IconSize.large
            ),
            MomijiTheme.colors.action
        )
    }
}
