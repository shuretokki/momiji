package io.github.shuretokki.momiji.plugin

import androidx.datastore.core.DataStore
import io.github.shuretokki.momiji.verify.forgetAccount
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

class PluginLibrary(
    private val download: suspend (url: String) -> String,
    codeDirectory: File,
    private val store: DataStore<PluginStore>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val forgetSignIn: suspend (String) -> Unit = ::forgetAccount
) {
    private val lock = Mutex()
    private val code = PluginCode(codeDirectory)
    private val undoHashes = mutableSetOf<String>()
    private val mutableLists =
        MutableStateFlow(emptyMap<String, List<ListedPlugin>>())

    /** Observe loaded lists by address for this app session. */
    val lists = mutableLists.asStateFlow()

    internal val snapshots get() = store.data

    /**
     * Register an HTTPS list address once, without fetching its list.
     *
     * @param url List address without embedded credentials.
     * @return Saved store with this address included.
     */
    suspend fun addList(url: String): PluginStore = change {
        require(isHttps(url)) { "Expected an HTTPS list URL" }
        copy(lists = (lists + url).distinct())
    }

    /**
     * Remove a registered address and keep its installed plugins.
     *
     * @param url Exact list address to remove.
     * @return Saved store, unchanged if this address was absent.
     */
    suspend fun removeList(url: String): PluginStore =
        change { copy(lists = lists - url) }

    /**
     * Fetch a list and replace its cached entries on success.
     *
     * @param url HTTPS list address without embedded credentials.
     * @return Parsed entries, or an empty list if none are usable.
     * @throws IOException If downloading this list fails.
     * @throws IllegalArgumentException If this URL or list is invalid.
     */
    suspend fun loadList(url: String) = withContext(ioDispatcher) {
        require(isHttps(url)) { "Expected an HTTPS list URL" }
        parsePluginList(download(url)).getOrThrow().also { list ->
            mutableLists.update { it + (url to list) }
        }
    }

    /**
     * Install a plugin, or update an installed one.
     *
     * Downloaded code needs a registered list and a matching install
     * or update action. Installing a file with an existing plugin ID
     * and a different site clears prior permissions and sign-in.
     *
     * @param listUrl Address that identifies this plugin's list.
     * @param entry Listed version and metadata to install.
     * @param updating Whether a downloaded plugin must already exist.
     * @param text Plugin code from a file, or null to download code.
     * @return Saved plugin and whether its revision or code changed.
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
            val kept = p?.keptFor(entry, forgetSignIn)
            if (kept != null && old == rev) return@change this
            val next = kept?.withRevision(rev, old)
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
     * Install a plugin from a file or replace a matching installation.
     *
     * Closes this file's stream after reading its contents.
     *
     * @param open Opens a readable stream for this file.
     * @return Installed plugin backed by this file's code.
     * @throws IllegalArgumentException If this file is invalid or too
     *     large.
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

    /**
     * Switch to a verified previous revision and clear rollback state.
     *
     * @param listUrl List address for this installed plugin.
     * @param id Plugin identifier within that list.
     * @return Saved store after switching revisions.
     * @throws IOException If previous code cannot be read or verified.
     */
    suspend fun goBack(listUrl: String, id: String) = change {
        val p = installed.first { it.matches(listUrl, id) }
        val rev = checkNotNull(p.previous) { "No previous revision" }
        val _ = code.readVerified(rev)
        val back = p.withRevision(rev, null)
        copy(installed = installed - p + back)
    }

    /**
     * Remove a plugin, clear its sign-in and retain code for undo.
     *
     * @param listUrl List address for this plugin.
     * @param id Plugin identifier within that list.
     * @return Saved store with any matching plugin removed.
     */
    suspend fun uninstall(listUrl: String, id: String) = change {
        val key = SourceKey(listUrl, id)
        forgetSignIn(key.profile)
        val (gone, kept) = installed.partition { it.source == key }
        undoHashes += gone.flatMap { it.hashes() }
        copy(installed = kept)
    }

    /**
     * Restore a removed plugin with sign-in disabled.
     *
     * If a plugin with a matching key is installed, keep that plugin.
     *
     * @param plugin Installation to restore.
     * @return Saved store on success, or a failed result on I/O error.
     */
    suspend fun restore(plugin: InstalledPlugin): Result<PluginStore> =
        try {
            val saved = change {
                if (installed.any { it.source == plugin.source }) {
                    return@change this
                }
                val _ = code.readVerified(plugin.current)
                val hosts = plugin.hosts.copy(signedIn = false)
                copy(installed = installed + plugin.copy(hosts = hosts))
            }
            Result.success(saved)
        } catch (e: IOException) {
            Result.failure(e)
        }

    /**
     * Read installed code after checking its saved hash.
     *
     * @param revision Version and hash of code to load.
     * @return Verified code as UTF-8 text.
     * @throws IOException If code is unreadable, missing or mismatched.
     */
    suspend fun readCode(revision: Revision): String = lock.withLock {
        val buf = withContext(ioDispatcher) {
            code.readVerified(revision)
        }
        buf.decodeToString()
    }

    /**
     * Save a change to one installed plugin by its source key.
     *
     * @param key List address and plugin identifier to match.
     * @param block Change to apply when a matching plugin exists.
     * @return Saved store, unchanged if this plugin was absent.
     */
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
        edit: suspend PluginStore.() -> PluginStore
    ): PluginStore = lock.withLock {
        withContext(ioDispatcher + NonCancellable) {
            val saved = store.updateData { it.edit() }
            val used = saved.installed.flatMap { it.hashes() }.toSet()
            code.deleteUnused(used + undoHashes)
            saved
        }
    }
}

/**
 * Report what an install or update saved.
 *
 * @property plugin Plugin after saving a revision.
 * @property version Version supplied by this install or update.
 * @property changed Whether this revision differs from what was saved.
 * @property sameVersion Whether different code kept its old version.
 */
data class PluginUpdate(
    val plugin: InstalledPlugin,
    val version: String,
    val changed: Boolean,
    val sameVersion: Boolean
)

private fun InstalledPlugin.matches(url: String, id: String) =
    listUrl == url && this.id == id

// a file for another site must not inherit any permission
private suspend fun InstalledPlugin.keptFor(
    entry: ListedPlugin,
    forgetSignIn: suspend (String) -> Unit
) = takeIf { listUrl != OWN_FILES || site == entry.site }
    .also { if (it == null) forgetSignIn(source.profile) }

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

private fun InstalledPlugin.hashes() =
    listOfNotNull(current.sha256, previous?.sha256)
