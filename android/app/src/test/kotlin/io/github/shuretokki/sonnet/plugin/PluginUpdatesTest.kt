package io.github.shuretokki.sonnet.plugin

import java.io.IOException
import kotlinx.coroutines.CoroutineStart.UNDISPATCHED
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val SIX_HOURS_MS = 21_600_000L

class PluginUpdatesTest {
    @get:Rule
    val directory = TemporaryFolder()
    private val plugin = healthTestPlugin
    private val store = MemoryPluginStore(
        PluginStore(listOf(plugin.listUrl), listOf(plugin))
    )
    private var now = 0L

    private fun list(version: String) =
        """[{"id":"${plugin.id}","name":"Demo","lang":"en",
            "site":"https://example.org","version":"$version",
            "url":"https://example.org/demo.js",
            "iconUrl":"https://example.org/icon.png"}]"""

    private fun library(download: suspend () -> String) = PluginLibrary(
        { download() },
        directory.root,
        store,
        Dispatchers.Unconfined
    )

    private fun updates(library: PluginLibrary) =
        PluginUpdates(library, store.data) { now }

    @Test
    fun refresh_asksListOncePerSixHours() = runBlocking {
        var calls = 0
        val updates = updates(
            library {
                if (++calls > 1) throw IOException("Offline")
                list("2")
            }
        )
        updates.refresh()
        now = SIX_HOURS_MS - 1
        updates.refresh()
        assertEquals(1, calls)
        now = SIX_HOURS_MS
        updates.refresh()
        assertEquals(2, calls)
        assertEquals(listOf(plugin), updates.updates.first())
    }

    @Test
    fun refresh_asksAgainAfterCancel() = runBlocking {
        var calls = 0
        val updates = updates(
            library {
                if (++calls == 1) awaitCancellation() else list("2")
            }
        )
        launch(start = UNDISPATCHED) { updates.refresh() }
            .cancelAndJoin()
        updates.refresh()
        assertEquals(listOf(plugin), updates.updates.first())
    }

    @Test
    fun updates_followListLoadedElsewhere() = runBlocking {
        var version = "2"
        val library = library { list(version) }
        val updates = updates(library)
        updates.refresh()
        version = "3"
        val _ = library.loadList(plugin.listUrl)
        val _ = store.updateData {
            val new = plugin.copy(current = Revision("3", "demo"))
            it.copy(installed = listOf(new))
        }
        assertTrue(updates.updates.first().isEmpty())
    }
}
