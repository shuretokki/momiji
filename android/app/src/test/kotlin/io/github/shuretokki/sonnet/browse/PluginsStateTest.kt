package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.plugin.CheckboxSelection
import io.github.shuretokki.sonnet.plugin.HostRules
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.ListedPlugin
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.Revision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val LIST = "https://plugins.example/list"
private const val SITE = "https://example.org"

class PluginsStateTest {
    private val installed = InstalledPlugin(
        "one",
        "One",
        SITE,
        "English",
        "$SITE/icon",
        LIST,
        current = Revision("1.0", "hash"),
        hosts = HostRules(SITE)
    )
    private val listed = mapOf(
        LIST to listOf(
            listing("one", "One", "English", "1.1"),
            listing("two", "Two", "English", "1.0"),
            listing("tiga", "Tiga", "Indonesian", "1.0")
        )
    )

    @Test
    fun separatesInstalledFromAvailable() {
        val s = state(PluginSearch())
        assertTrue(s.installed.single().hasUpdate)
        assertEquals(listOf("Two", "Tiga"), s.names())
        assertEquals(listOf("English", "Indonesian"), s.languages)
    }

    @Test
    fun filtersByTermAndLanguage() {
        assertEquals(listOf("Two"), state(PluginSearch(" tw")).names())
        val search = PluginSearch(language = "Indonesian")
        assertEquals(listOf("Tiga"), state(search).names())
    }

    @Test
    fun threeWayFilterCyclesThroughEachChoice() {
        val include = CheckboxSelection().next("a")
        val exclude = include.next("a")
        assertEquals(CheckboxSelection(include = listOf("a")), include)
        assertEquals(CheckboxSelection(exclude = listOf("a")), exclude)
        assertEquals(CheckboxSelection(), exclude.next("a"))
    }

    private fun state(search: PluginSearch) = pluginsState(
        PluginStore(listOf(LIST), listOf(installed)),
        listed,
        search,
        PluginStatus()
    )

    private fun PluginsState.names() = available.map { it.plugin.name }

    private fun listing(
        id: String,
        name: String,
        lang: String,
        version: String
    ) = ListedPlugin(id, name, SITE, lang, version, SITE, SITE)
}
