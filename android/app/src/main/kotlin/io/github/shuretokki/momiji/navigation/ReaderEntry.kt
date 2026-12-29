package io.github.shuretokki.momiji.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.reader.ReaderLinks
import io.github.shuretokki.momiji.reader.ReaderScreen
import io.github.shuretokki.momiji.routes.NovelPage

/**
 * Register chapter reader pages that open from a stored reading place.
 *
 * @param stack Back stack for reader settings, novel links, and Back.
 */
internal fun EntryProviderScope<NavKey>.readerEntry(
    stack: NavBackStack<NavKey>
) {
    entry<ReadPage>(
        metadata = { mapOf(ROUTE_KEY to it) }
    ) { route ->
        val app = momijiApp()
        val plugins = installedPlugins() ?: return@entry
        val p = plugins.find(route.novel.source)
        val model = viewModel {
            readerViewModel(route, p, app)
        }
        val state by model.state.collectAsStateWithLifecycle()
        WithSourceIcon(p) {
            ReaderScreen(
                state,
                model,
                ReaderLinks(
                    onBack = { val _ = stack.remove(route) },
                    onSettings = { comic ->
                        stack.open(readingSettingsPage(comic))
                    },
                    onNovel = { stack.leaveFor(route) }
                ),
                isTopEntry = stack.lastOrNull() == route
            )
        }
    }
}

/**
 * Close a reader and reuse an underlying page for its novel if present.
 *
 * @param reader Top reader route on a stack with an earlier page.
 */
private fun NavBackStack<NavKey>.leaveFor(reader: ReadPage) {
    val novel = reader.novel
    val _ = remove(reader)
    val below = last() as? NovelPage
    if (below?.source != novel.source || below.path != novel.path) {
        open(novel)
    }
}
