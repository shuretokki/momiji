package io.github.shuretokki.sonnet.plugin

import androidx.datastore.core.DataStore
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

/**
 * What an install or update did.
 *
 * @property changed Whether this plugin runs other code than before.
 * @property sameVersion Whether that other code kept its old version.
 */
data class PluginUpdate(
    val plugin: InstalledPlugin,
    val version: String,
    val changed: Boolean,
    val sameVersion: Boolean
)

class PluginLibrary(
    private val download: suspend (url: String) -> String,
    codeDirectory: File,
    private val store: DataStore<PluginStore>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val lock = Mutex()
    private val code = PluginCode(codeDirectory)

    suspend fun addList(url: String): PluginStore = change {
        require(isHttps(url)) { "Expected an HTTPS list URL" }
        copy(lists = (lists + url).distinct())
    }

    suspend fun removeList(url: String): PluginStore =
        change { copy(lists = lists - url) }

    suspend fun loadList(url: String) = withContext(ioDispatcher) {
        require(isHttps(url)) { "Expected an HTTPS list URL" }
        parsePluginList(download(url)).getOrThrow()
    }

    /**
     * Install a plugin, or update an installed one.
     *
     * @param text Its code when a person added it from a file. Null
     *   downloads code from [entry], which needs a registered list.
     */
    internal suspend fun install(
        listUrl: String,
        entry: ListedPlugin,
        updating: Boolean = false,
        text: String? = null
    ): PluginUpdate = withContext(ioDispatcher) {
        require(text != null || isHttps(entry.url))
        val bytes = (text ?: download(entry.url)).encodeToByteArray()
        require(bytes.size <= PLUGIN_LIMIT_BYTES) { "Code too large" }
        val rev = Revision(entry.version, code.sha256(bytes))
        var old: Revision? = null
        val saved = change {
            val p = installed.find { it.matches(listUrl, entry.id) }
            if (text == null) {
                require(listUrl in lists) { "List is not registered" }
                check(updating == (p != null)) {
                    "Invalid install state"
                }
            }
            old = p?.current
            code.write(rev, bytes)
            val kept = p?.takeIf { it.accepts(entry) }
            if (kept != null && old == rev) return@change this
            val next = kept
                ?.copy(current = rev, previous = old, lastCheck = null)
                ?: entry.installed(listUrl, rev)
            copy(installed = installed - listOfNotNull(p) + next)
        }
        val p = saved.installed.first { it.matches(listUrl, entry.id) }
        val changed = old != rev
        PluginUpdate(
            p,
            rev.version,
            changed,
            sameVersion = changed && old?.version == rev.version
        )
    }

    /**
     * Add a plugin from a person's own file, or replace it.
     *
     * @param open Opens that file.
     * @throws IllegalArgumentException If this is not a plugin file.
     */
    suspend fun addFile(open: () -> InputStream): InstalledPlugin =
        withContext(ioDispatcher) {
            val json = open().source().buffer().use {
                require(!it.request(PLUGIN_LIMIT_BYTES + 1L)) {
                    "File too large"
                }
                it.readUtf8()
            }
            val file = parsePluginFile(json)
            install(OWN_FILES, file.entry(), text = file.code).plugin
        }

    suspend fun goBack(listUrl: String, id: String) = change {
        val p = installed.first { it.matches(listUrl, id) }
        val rev = checkNotNull(p.previous) { "No previous revision" }
        val _ = code.readVerified(rev)
        val back =
            p.copy(current = rev, previous = null, lastCheck = null)
        copy(installed = installed - p + back)
    }

    /** Remove a plugin. Its code stays until another plugin changes. */
    suspend fun uninstall(listUrl: String, id: String) =
        change(cleanUp = false) {
            val kept = installed.filterNot { it.matches(listUrl, id) }
            copy(installed = kept)
        }

    /** Bring back a plugin that was just removed. */
    suspend fun restore(plugin: InstalledPlugin) = change {
        val _ = code.readVerified(plugin.current)
        val rest = installed.filterNot {
            it.matches(plugin.listUrl, plugin.id)
        }
        copy(installed = rest + plugin)
    }

    suspend fun readCode(revision: Revision): String = lock.withLock {
        val buf = withContext(ioDispatcher) {
            code.readVerified(revision)
        }
        buf.decodeToString()
    }

    suspend fun edit(
        key: SourceKey,
        block: (InstalledPlugin) -> InstalledPlugin
    ): PluginStore = change {
        copy(
            installed = installed.map {
                if (it.matches(key.listUrl, key.id)) block(it) else it
            }
        )
    }

    private suspend fun change(
        cleanUp: Boolean = true,
        edit: PluginStore.() -> PluginStore
    ): PluginStore = lock.withLock {
        withContext(ioDispatcher + NonCancellable) {
            val saved = store.updateData { it.edit() }
            if (!cleanUp) return@withContext saved
            val used = saved.installed.flatMap { p ->
                listOfNotNull(p.current.sha256, p.previous?.sha256)
            }.toSet()
            code.deleteUnused(used)
            saved
        }
    }
}

// a file for another site must not inherit any permission
private fun InstalledPlugin.accepts(entry: ListedPlugin) =
    listUrl != OWN_FILES || site == entry.site

private fun InstalledPlugin.matches(url: String, id: String) =
    listUrl == url && this.id == id

private fun ListedPlugin.installed(listUrl: String, rev: Revision) =
    InstalledPlugin(
        id,
        name,
        site,
        lang,
        iconUrl,
        listUrl,
        rev,
        hosts = HostRules(site)
    )
