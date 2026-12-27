package io.github.shuretokki.sonnet.plugin

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PluginStoreHealthTest {
    @get:Rule
    val directory = TemporaryFolder()

    private fun check(vararg results: Pair<HealthStep, HealthOutcome>) =
        PluginCheck(healthTestPlugin.current, 0, results.toMap())

    @Test
    fun recordUse_changesOnlyItsOwnStep() = runBlocking {
        val old = check(
            HealthStep.Popular to HealthOutcome.Unavailable,
            HealthStep.Cover to HealthOutcome.Broken
        )
        val p = healthTestPlugin.copy(lastCheck = old)
        val db = MemoryPluginStore(PluginStore(installed = listOf(p)))
        db.recordUse(p, HealthStep.Popular, HealthOutcome.Working)
        val want = check(
            HealthStep.Popular to HealthOutcome.Working,
            HealthStep.Cover to HealthOutcome.Broken
        )
        assertEquals(want, db.plugin.health)
    }

    @Test
    fun state_warnsWhileNovelsCanStillBeRead() {
        val ok = HealthOutcome.Working
        val down = HealthOutcome.Unavailable
        val open = HealthStep.Popular to ok
        val shut = HealthStep.Popular to down
        val cases = mapOf(
            check(open) to HealthState.Working,
            check(open, HealthStep.Cover to down) to
                HealthState.Warning,
            check(shut, HealthStep.Search to ok) to HealthState.Warning,
            check(open, HealthStep.Novel to HealthOutcome.Verification)
                to HealthState.Warning,
            check(shut, HealthStep.Search to down) to
                HealthState.Failed,
            check(open, HealthStep.Chapter to down) to
                HealthState.Failed
        )
        for ((check, want) in cases) assertEquals(want, check.state)
    }

    @Test
    fun health_ignoresResultsFromOlderVersionsOfSonnet() {
        val p = healthTestPlugin.copy(lastCheck = check())
        assertNull(p.health)
    }

    @Test
    fun oldStore_loadsWithoutDetails() = runBlocking {
        val json = """
            {"lists":["https://example.org/list.json"],
             "installed":[{"id":"demo","name":"Demo","lang":"en",
              "site":"https://example.org","iconUrl":"",
              "listUrl":"https://example.org/list.json",
              "current":{"version":"1","sha256":"demo"},
              "hosts":{"site":"https://example.org"}}]}
        """.trimIndent()
        val db = pluginSerializer.readFrom(json.byteInputStream())
        val p = db.installed.single()
        assertEquals(listOf(p.listUrl), db.lists)
        assertEquals("demo", p.id)
        assertNull(p.details)
    }

    @Test
    fun oldStore_defaultsNullLists() = runBlocking {
        val json = """{"lists":null}"""
        val db = pluginSerializer.readFrom(json.byteInputStream())
        assertEquals(pluginSerializer.defaultValue.lists, db.lists)
    }

    @Test
    fun update_clearsHealthAndRejectsStaleChecks() = runBlocking {
        val url = "https://example.org/list.json"
        val db = MemoryPluginStore(PluginStore(lists = listOf(url)))
        var code = "demo v1"
        val lib = PluginLibrary({ code }, directory.root, db)
        val p = lib.install(url, entry).plugin
        val good = mapOf(HealthStep.Code to HealthOutcome.Working)
        db.recordCheck(p, good)
        assertEquals(good, db.plugin.health?.results)
        val meta = PluginDetails(hasAccounts = true)
        val _ = lib.edit(p.source) { it.copy(details = meta) }
        code = "demo v2"
        val next = lib.install(
            url,
            entry.copy(version = "2"),
            updating = true
        ).plugin
        assertNull(db.plugin.lastCheck)
        assertNull(next.details)
        db.recordCheck(p, good)
        assertNull(db.plugin.lastCheck)
        db.recordCheck(next, good)
        val _ = lib.edit(next.source) { it.copy(details = meta) }
        val _ = lib.goBack(url, entry.id)
        assertEquals(p.current, db.plugin.current)
        assertNull(db.plugin.lastCheck)
        assertNull(db.plugin.details)
    }

    @Test
    fun restore_bringsBackPluginWithItsCode() = runBlocking {
        val url = "https://example.org/list.json"
        val db = MemoryPluginStore(PluginStore(lists = listOf(url)))
        val wiped = mutableListOf<String>()
        val lib = PluginLibrary({ "demo v1" }, directory.root, db) {
            wiped += it
        }
        val p = lib.install(url, entry).plugin
        val _ = lib.uninstall(url, p.id)
        assertEquals(0, db.data.value.installed.size)
        assertEquals(listOf(p.source.profile), wiped)
        val _ = lib.addList("https://example.com/list.json")
        val prior = p.copy(hosts = p.hosts.copy(signedIn = true))
        val _ = lib.restore(prior)
        assertEquals(p, db.plugin)
        assertEquals("demo v1", lib.readCode(p.current))
    }

    @Test
    fun restore_keepsReinstallOrReportsMissingCode() = runBlocking {
        val url = "https://example.org/list.json"
        val db = MemoryPluginStore(PluginStore(lists = listOf(url)))
        var code = "old"
        val lib = PluginLibrary({ code }, directory.root, db) {}
        val old = lib.install(url, entry).plugin
        val _ = lib.uninstall(url, old.id)
        code = "new"
        val newer = lib.install(url, entry.copy(version = "2")).plugin
        val file = directory.root.resolve("${old.current.sha256}.js")
        assertTrue(file.delete())
        assertTrue(lib.restore(old).isSuccess)
        assertEquals(newer, db.plugin)
        val _ = lib.uninstall(url, newer.id)
        val res = lib.restore(old)
        val err = res.exceptionOrNull()
        assertEquals("Plugin code is missing", err?.message)
        assertTrue(db.data.value.installed.isEmpty())
    }
}

private val entry = ListedPlugin(
    "demo",
    "Demo",
    "https://example.org",
    "en",
    "1",
    "https://example.org/source.js",
    "https://example.org/icon.png"
)

internal val healthTestPlugin = InstalledPlugin(
    id = "demo",
    name = "Demo",
    site = "https://example.org",
    lang = "en",
    iconUrl = "https://example.org/icon.png",
    listUrl = "https://example.org/list.json",
    current = Revision("1", "demo"),
    hosts = HostRules("https://example.org")
)

internal class MemoryPluginStore(initial: PluginStore) :
    DataStore<PluginStore> {
    override val data = MutableStateFlow(initial)
    val plugin get() = data.value.installed.single()

    override suspend fun updateData(
        transform: suspend (PluginStore) -> PluginStore
    ): PluginStore = transform(data.value).also { data.value = it }
}
