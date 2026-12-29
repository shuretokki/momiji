package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.HostAccess
import io.github.shuretokki.momiji.plugin.HostRules
import io.github.shuretokki.momiji.plugin.MemoryPluginStore
import io.github.shuretokki.momiji.plugin.OWN_FILES
import io.github.shuretokki.momiji.plugin.PluginLibrary
import io.github.shuretokki.momiji.plugin.PluginStore
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.healthTestPlugin
import io.github.shuretokki.momiji.plugin.source
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupPluginsTest {
    @get:Rule
    val directory = TemporaryFolder()

    private val remote = healthTestPlugin.source
    private val local = SourceKey(OWN_FILES, "local")

    @Test
    fun encodeBackup_roundTripsOnlyPluginIdentities() {
        val plugin = healthTestPlugin.copy(
            hosts = healthTestPlugin.hosts.copy(signedIn = true),
            settings = mapOf("device-only" to JsonPrimitive(true))
        )
        val store = PluginStore(
            listOf(remote.listUrl),
            listOf(
                plugin,
                plugin.copy(listUrl = OWN_FILES, id = local.id)
            )
        )
        val bytes = NovelShelf().encodeBackup(BackupPlugins(store))
        val doc = readLibraryBackup(bytes.inputStream())
        assertEquals(2, doc.version)
        assertEquals(
            BackupPlugins(
                listOf(remote.listUrl),
                listOf(remote, local)
            ),
            doc.plugins
        )
        val json = Json.parseToJsonElement(bytes.decodeToString())
        val meta = json.jsonObject.getValue("plugins").jsonObject
        assertEquals(setOf("lists", "installed"), meta.keys)
        for (key in meta.getValue("installed").jsonArray) {
            assertEquals(setOf("listUrl", "id"), key.jsonObject.keys)
        }
        val _ = assertThrows(SerializationException::class.java) {
            val _ = Json.decodeFromString<LegacyBackup>(
                bytes.decodeToString()
            )
        }
    }

    @Test
    fun readLibraryBackup_readsVersionOneWithoutPluginChanges() {
        val json = """
            {"format":"momiji-library","version":1,"novels":[]}
        """.trimIndent()
        val doc = readLibraryBackup(json.byteInputStream())
        assertEquals(1, doc.version)
        assertEquals(BackupPlugins(), doc.plugins)
    }

    @Test
    fun readLibraryBackup_rejectsBadListAndPluginAddresses() {
        val plugins = BackupPlugins(
            listOf(remote.listUrl),
            listOf(remote)
        )
        val json = NovelShelf().encodeBackup(plugins).decodeToString()
        val last = json.lastIndexOf(remote.listUrl)
        val span = last until last + remote.listUrl.length
        val urls = listOf(
            "http://example.org/list.json",
            "https://user@example.org/list.json",
            "invalid"
        )
        for (url in urls) {
            rejects(json.replaceFirst(remote.listUrl, url))
            rejects(json.replaceRange(span, url))
        }
        rejects(json.replaceFirst(remote.listUrl, OWN_FILES))
        rejects(json.replace("\"id\":\"${remote.id}\"", "\"id\":\"\""))
    }

    @Test
    fun restoreBackup_skipsExistingOnRepeat() = runBlocking {
        val db = MemoryPluginStore(PluginStore())
        val fetched = mutableListOf<String>()
        val lib = library(db) { url ->
            fetched += url
            if (url == remote.listUrl) pluginList else "fixture code"
        }
        val backup = BackupPlugins(
            installed = listOf(remote, remote, local)
        )
        val plan = backup.planRestore(db.data.value)
        assertEquals(setOf(remote.listUrl), plan.lists)
        assertEquals(listOf(remote), plan.remote)
        assertEquals(listOf(local), plan.files)
        assertEquals(emptyList<String>(), fetched)

        assertFalse(lib.restoreBackup(plan).hasFailures)
        assertEquals(listOf(remote.listUrl), db.data.value.lists)
        assertEquals(remote, db.plugin.source)
        assertEquals("fixture code", lib.readCode(db.plugin.current))
        assertEquals(HostRules(db.plugin.site), db.plugin.hosts)
        val host = "https://unrelated.net/".toHttpUrl()
        assertEquals(HostAccess.Unknown, db.plugin.hosts.check(host))

        val retry = backup.planRestore(db.data.value)
        assertEquals(
            PluginRestorePlan(emptySet(), emptyList(), listOf(local)),
            retry
        )
        assertFalse(lib.restoreBackup(retry).hasFailures)
        assertFalse(lib.restoreBackup(plan).hasFailures)
        assertEquals(listOf(remote.listUrl, codeUrl), fetched)
    }

    @Test
    fun restoreBackup_reportsFailuresAndContinues() = runBlocking {
        val db = MemoryPluginStore(PluginStore())
        val lib = library(db) { url ->
            when (url) {
                remote.listUrl -> pluginList
                codeUrl -> "fixture code"
                else -> throw IOException("Unavailable")
            }
        }
        val offline = SourceKey("https://offline.example/list", "a")
        val missing = remote.copy(id = "missing")
        val broken = remote.copy(id = "broken")
        val backup = BackupPlugins(
            installed = listOf(offline, missing, broken, remote)
        )

        val errs = lib.restoreBackup(backup.planRestore(db.data.value))

        assertEquals(listOf(offline.listUrl), errs.lists)
        assertEquals(listOf(offline, missing, broken), errs.plugins)
        assertEquals(listOf(remote.listUrl), db.data.value.lists)
        assertEquals(remote, db.plugin.source)
    }

    private fun rejects(json: String) {
        val _ = assertThrows(IllegalArgumentException::class.java) {
            val _ = readLibraryBackup(json.byteInputStream())
        }
    }

    private fun library(
        db: MemoryPluginStore,
        fetch: suspend (String) -> String
    ) = PluginLibrary(fetch, directory.root, db, Dispatchers.Unconfined)

    private val codeUrl = "https://example.org/demo.js"
    private val pluginList = """
        [
          {"id":"${remote.id}","name":"Demo","lang":"en",
           "site":"https://example.org","version":"2","url":"$codeUrl",
           "iconUrl":"https://example.org/icon.png"},
          {"id":"broken","name":"Broken","lang":"en",
           "site":"https://example.org","version":"1",
           "url":"https://example.org/broken.js",
           "iconUrl":"https://example.org/icon.png"}
        ]
    """.trimIndent()

    @Serializable
    private data class LegacyBackup(
        val format: String,
        val version: Int,
        val novels: List<BackupNovel>
    )
}
