package io.github.shuretokki.sonnet.plugin

import androidx.datastore.core.DataStore
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PluginUpdate(
    val plugin: InstalledPlugin,
    val version: String,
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

    suspend fun install(listUrl: String, entry: ListedPlugin) =
        save(listUrl, entry, updating = false).plugin

    suspend fun update(listUrl: String, entry: ListedPlugin) =
        save(listUrl, entry, updating = true)

    private suspend fun save(
        listUrl: String,
        entry: ListedPlugin,
        updating: Boolean
    ): PluginUpdate = withContext(ioDispatcher) {
        require(isHttps(entry.url) && isHttps(entry.iconUrl))
        val bytes = download(entry.url).encodeToByteArray()
        require(bytes.size <= PLUGIN_LIMIT_BYTES) { "Code too large" }
        val rev = Revision(entry.version, code.sha256(bytes))
        var old: Revision? = null
        val saved = change {
            require(listUrl in lists) { "List is not registered" }
            val p = installed.find { it.matches(listUrl, entry.id) }
            check(updating == (p != null)) { "Invalid install state" }
            old = p?.current
            code.write(rev, bytes)
            if (old == rev) return@change this
            val next =
                p?.copy(current = rev, previous = old, lastCheck = null)
                    ?: InstalledPlugin(
                        entry.id,
                        entry.name,
                        entry.site,
                        entry.lang,
                        entry.iconUrl,
                        listUrl,
                        rev,
                        hosts = HostRules(entry.site)
                    )
            copy(installed = installed - listOfNotNull(p) + next)
        }
        val p = saved.installed.first { it.matches(listUrl, entry.id) }
        val same = old?.version == rev.version && old != rev
        PluginUpdate(p, rev.version, sameVersion = same)
    }

    suspend fun goBack(listUrl: String, id: String) = change {
        val p = installed.first { it.matches(listUrl, id) }
        val rev = checkNotNull(p.previous) { "No previous revision" }
        val _ = code.readVerified(rev)
        val back =
            p.copy(current = rev, previous = null, lastCheck = null)
        copy(installed = installed - p + back)
    }

    suspend fun uninstall(listUrl: String, id: String) = change {
        val kept = installed.filterNot { it.matches(listUrl, id) }
        copy(installed = kept)
    }

    suspend fun readCode(revision: Revision): String = lock.withLock {
        val buf = withContext(ioDispatcher) {
            code.readVerified(revision)
        }
        buf.decodeToString()
    }

    suspend fun setHostAllowed(
        listUrl: String,
        id: String,
        host: String,
        allowed: Boolean
    ): PluginStore = change {
        val p = installed.first { it.matches(listUrl, id) }
        val name = host.trim().lowercase().trimEnd('.')
        require(name.isNotEmpty()) { "Expected a host name" }
        val (site, allow, deny) = p.hosts
        val rules = if (allowed) {
            HostRules(site, allow + name, deny - name)
        } else {
            HostRules(site, allow - name, deny + name)
        }
        copy(installed = installed - p + p.copy(hosts = rules))
    }

    private suspend fun change(
        edit: PluginStore.() -> PluginStore
    ): PluginStore = lock.withLock {
        withContext(ioDispatcher + NonCancellable) {
            val saved = store.updateData { it.edit() }
            val used = saved.installed.flatMap { p ->
                listOfNotNull(p.current.sha256, p.previous?.sha256)
            }.toSet()
            code.deleteUnused(used)
            saved
        }
    }
}

private fun InstalledPlugin.matches(url: String, id: String) =
    listUrl == url && this.id == id
