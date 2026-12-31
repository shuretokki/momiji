package io.github.shuretokki.momiji.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.reader.ReaderLinks
import io.github.shuretokki.momiji.reader.ReaderScreen
import io.github.shuretokki.momiji.reader.rememberPictureSave
import io.github.shuretokki.momiji.routes.NovelPage
import kotlinx.serialization.json.Json

private const val READER_POSITION_KEY = "position"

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
            val saved = createSavedStateHandle()
            val at = saved.get<String>(READER_POSITION_KEY)?.let {
                Json.decodeFromString<ReadingPlace>(it)
            }
            val start = at?.let {
                route.copy(place = it, resumeFromShelf = false)
            } ?: route
            readerViewModel(start, p, app, onVisiblePosition = {
                saved[READER_POSITION_KEY] = Json.encodeToString(it)
            })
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
                    onNovel = { stack.leaveFor(route) },
                    onSave = rememberPictureSave(app.notices)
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
