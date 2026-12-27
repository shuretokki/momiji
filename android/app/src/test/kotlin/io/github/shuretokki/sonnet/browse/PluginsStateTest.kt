package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.plugin.CheckboxSelection
import io.github.shuretokki.sonnet.plugin.HostRules
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.ListedPlugin
import io.github.shuretokki.sonnet.plugin.PluginSite
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.Revision
import io.github.shuretokki.sonnet.plugin.SourceKey
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val LIST = "https://plugins.example/list"
private const val SITE = "https://example.org"

class PluginsStateTest {
    private val installed = InstalledPlugin(
        "one",
        "One",
        PluginSite(SITE),
        "English",
        "$SITE/icon",
        LIST,
        current = Revision("1.0", "hash"),
        hosts = HostRules(PluginSite(SITE))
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
        assertEquals(listOf("Tiga", "Two"), s.names())
        assertEquals(
            mapOf("English" to 1, "Indonesian" to 1),
            s.languageCounts
        )
    }

    @Test
    fun namesListsAndCountsTheirPlugins() {
        val list = state(PluginSearch()).lists.single()
        assertEquals("plugins.example", list.name)
        assertEquals(3, list.count)
        val hosted = PluginList(
            "https://raw.githubusercontent.com/owner/repo/main/a.json"
        )
        assertEquals("repo" to "owner", hosted.name to hosted.owner)
        assertEquals("https://github.com/owner/repo", hosted.repository)
        assertNull(list.repository)
    }

    @Test
    fun newPluginStaysAvailableWhileItsMarkShows() {
        val key = SourceKey(LIST, "one")
        val status = PluginStatus(justInstalled = setOf(key))
        val s = state(PluginSearch(), status = status)
        assertTrue(s.installed.isEmpty())
        assertEquals(listOf("One", "Tiga", "Two"), s.names())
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

    @Test
    fun defaultsToFirstSupportedPhoneLanguage() {
        val phone = listOf(Locale.FRENCH, Locale.forLanguageTag("id"))
        assertEquals(
            listOf("Tiga"),
            state(PluginSearch(), phone).names()
        )
        val all = PluginSearch(usePhoneLanguage = false)
        assertEquals(listOf("Tiga", "Two"), state(all, phone).names())
        assertEquals(
            listOf("Tiga", "Two"),
            state(
                PluginSearch(),
                listOf(Locale.FRENCH)
            ).names()
        )
    }

    @Test
    fun selectsMatchingLanguageLabels() {
        val labels = mapOf(
            "id" to "Bahasa Indonesia",
            "es" to "Español",
            "en" to "English",
            "ar" to "\u200eالعربية"
        )
        val rows = labels.map { (tag, lang) ->
            listing(tag, tag, lang, "1.0")
        }
        for ((tag, lang) in labels) {
            val s = pluginsState(
                PluginStore(lists = listOf(LIST)),
                mapOf(LIST to rows),
                PluginSearch(),
                PluginStatus(),
                listOf(Locale.forLanguageTag(tag))
            )
            assertEquals(lang, s.selectedLanguage)
            assertEquals(listOf(tag), s.names())
        }
    }

    private fun state(
        search: PluginSearch,
        locales: List<Locale> = emptyList(),
        status: PluginStatus = PluginStatus()
    ) = pluginsState(
        PluginStore(listOf(LIST), listOf(installed)),
        listed,
        search,
        status,
        locales
    )

    private fun PluginsState.names() = available.map { it.plugin.name }

    private fun listing(
        id: String,
        name: String,
        lang: String,
        version: String
    ) = ListedPlugin(
        id,
        name,
        PluginSite(SITE),
        lang,
        version,
        SITE,
        SITE
    )
}
