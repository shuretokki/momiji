package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.reader.ReaderLinks
import io.github.shuretokki.sonnet.reader.ReaderScreen
import io.github.shuretokki.sonnet.routes.NovelPage

internal fun EntryProviderScope<NavKey>.readerEntry(
    stack: NavBackStack<NavKey>
) {
    entry<ReadPage>(
        metadata = { mapOf(ROUTE_KEY to it) }
    ) { route ->
        val app = sonnetApp()
        val plugins = installedPlugins() ?: return@entry
        val model = viewModel {
            readerViewModel(
                route,
                plugins.find(route.novel.source),
                app
            )
        }
        val state by model.state.collectAsStateWithLifecycle()
        WithSourceIcon(plugins.find(route.novel.source)) {
            ReaderScreen(
                state,
                model,
                ReaderLinks(
                    onBack = { val _ = stack.remove(route) },
                    onSettings = { stack.open(ReaderSettingsPage) },
                    onNovel = { stack.leaveFor(route) }
                )
            )
        }
    }
}

/** Close a reader and show its novel page, once, behind it. */
private fun NavBackStack<NavKey>.leaveFor(reader: ReadPage) {
    val novel = reader.novel
    val _ = remove(reader)
    val below = last() as? NovelPage
    if (below?.source != novel.source || below.path != novel.path) {
        open(novel)
    }
}
