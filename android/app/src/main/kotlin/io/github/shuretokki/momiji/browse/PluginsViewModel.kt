package io.github.shuretokki.momiji.browse

import android.os.LocaleList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.momiji.browse.health.PluginHealth
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.plugin.HealthStep
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.ListedPlugin
import io.github.shuretokki.momiji.plugin.PluginLibrary
import io.github.shuretokki.momiji.plugin.PluginStore
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.source
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class PluginsViewModel(
    private val library: PluginLibrary,
    store: Flow<PluginStore>,
    private val health: PluginHealth,
    override val preferences: PluginPreferences,
    private val notices: Notices,
    listUrl: String? = null
) : ViewModel(),
    PluginActions {
    private val listed =
        MutableStateFlow(emptyMap<String, List<ListedPlugin>>())
    private val search = MutableStateFlow(PluginSearch())
    private val status = MutableStateFlow(PluginStatus())

    private var checkJob: Job? = null

    val state =
        combine(store, listed, search, status) { db, lists, q, st ->
            val phone = LocaleList.getDefault()
            val langs = (0 until phone.size()).mapNotNull(phone::get)
            pluginsState(db, lists, q, st, langs)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(KEEP_STATE_MS),
            PluginsState()
        )

    init {
        val _ = viewModelScope.launch {
            store.map { it.lists }.distinctUntilChanged().collect {
                for (url in it - listed.value.keys) {
                    if (listUrl != null && url != listUrl) continue
                    run {
                        val entries = library.loadList(url)
                        listed.update { old -> old + (url to entries) }
                        null
                    }
                }
            }
        }
    }

    override fun addList(url: String) {
        val address = url.trim()
        status.update { it.copy(adding = address) }
        run {
            try {
                val entries = library.loadList(address)
                listed.update { it + (address to entries) }
                val _ = library.addList(address)
            } finally {
                status.update { it.copy(adding = null) }
            }
            null
        }
    }

    override fun removeList(url: String) = run {
        val _ = library.removeList(url)
        listed.update { it - url }
        null
    }

    override fun addFile(open: () -> InputStream) = run {
        try {
            notices.show(library.addFile(open).installedNotice())
            null
        } catch (_: IllegalArgumentException) {
            PluginNotice.InvalidFile
        } catch (_: SecurityException) {
            PluginNotice.InvalidFile
        }
    }

    override fun install(entry: PluginEntry) = run(entry.key) {
        val key = entry.key
        status.update {
            it.copy(justInstalled = it.justInstalled + key)
        }
        try {
            val new = library.install(key.listUrl, entry.plugin)
            notices.show(new.plugin.installedNotice())
            status.update { it.copy(installing = it.installing - key) }
            delay(INSTALL_MARK_MS)
        } finally {
            status.update {
                it.copy(justInstalled = it.justInstalled - key)
            }
        }
        null
    }

    override fun update(entry: PluginEntry) = run {
        val res = library.install(
            entry.key.listUrl,
            entry.plugin,
            updating = true
        )
        if (res.sameVersion) {
            PluginNotice.CodeChanged
        } else {
            notices.show(res.notice())
            null
        }
    }

    override fun goBack(plugin: InstalledPlugin) = run {
        val _ = library.goBack(plugin.listUrl, plugin.id)
        null
    }

    override fun uninstall(plugin: InstalledPlugin) = run {
        val _ = library.uninstall(plugin.listUrl, plugin.id)
        notices.show(
            plugin.uninstalledNotice {
                if (library.restore(plugin).isFailure) {
                    notices.show(plugin.restoreFailedNotice())
                }
            }
        )
        null
    }

    override fun search(search: PluginSearch) {
        this.search.value = search
    }

    override fun check(plugins: List<InstalledPlugin>) {
        if (checkJob?.isActive == true) return
        status.update { it.copy(offline = false) }
        checkJob = viewModelScope.launch {
            try {
                for (p in plugins) {
                    val online = health.check(p) { step ->
                        status.update {
                            it.copy(
                                checking = HealthProgress(p.name, step)
                            )
                        }
                    }
                    if (!online) {
                        status.update { it.copy(offline = true) }
                        break
                    }
                }
            } catch (_: IOException) {
                status.update {
                    it.copy(notice = PluginNotice.Unreachable)
                }
            } finally {
                status.update { it.copy(checking = null) }
            }
        }
    }

    override fun cancelCheck() {
        checkJob?.cancel()
    }

    private fun run(
        key: SourceKey? = null,
        block: suspend () -> PluginNotice?
    ) {
        val st = status.value
        if (key != null && key in st.installing) return
        status.value = if (key == null) {
            st.copy(
                pendingOperations = st.pendingOperations + 1,
                notice = null
            )
        } else {
            st.copy(installing = st.installing + key, notice = null)
        }
        val _ = viewModelScope.launch {
            val notice = try {
                block()
            } catch (_: IOException) {
                PluginNotice.Unreachable
            } catch (_: IllegalArgumentException) {
                PluginNotice.InvalidList
            }
            status.update { prior ->
                val next = key?.let {
                    prior.copy(installing = prior.installing - it)
                } ?: prior.copy(
                    pendingOperations = prior.pendingOperations - 1
                )
                next.copy(notice = notice ?: prior.notice)
            }
        }
    }
}

private const val KEEP_STATE_MS = 5_000L
private const val INSTALL_MARK_MS = 1_200L

/**
 * Prepare management rows from saved lists and installed plugins.
 *
 * A newly installed plugin stays available until its check mark ends.
 *
 * @param store Saved list addresses and installed plugins.
 * @param listed Loaded entries by list address. Missing lists add none.
 * @param search Text and language choices for available plugins.
 * @param status Pending actions, check progress and any notice.
 * @param locales Preferred phone languages in order, if available.
 * @return Installed and filtered rows, list counts and language counts.
 */
internal fun pluginsState(
    store: PluginStore,
    listed: Map<String, List<ListedPlugin>>,
    search: PluginSearch,
    status: PluginStatus,
    locales: List<Locale> = emptyList()
): PluginsState {
    val entries = store.lists.flatMap { url ->
        listed[url].orEmpty().map {
            PluginEntry(SourceKey(url, it.id), it)
        }
    }.associateBy { it.key }
    // keep a new plugin in place until its check mark has shown.
    val settled = store.installed.filterNot {
        it.source in status.justInstalled
    }
    val installed = settled.sortedBy { it.name.lowercase() }.map {
        PluginRow(it, entries[it.source], status)
    }
    val term = search.term.trim()
    val taken = settled.mapTo(mutableSetOf(), InstalledPlugin::source)
    val found = (entries - taken).values.filter {
        it.plugin.name.contains(term, ignoreCase = true)
    }.sortedBy { it.plugin.name.lowercase() }
    val sizes = entries.values.groupingBy { it.plugin.lang }.eachCount()
    val langs = sizes.keys.sorted().sortedByDescending(sizes::getValue)
    val lang = search.language ?: locales
        .takeIf { search.usePhoneLanguage }
        ?.firstNotNullOfOrNull { it.matchLanguage(langs) }
    val tally = found.groupingBy { it.plugin.lang }.eachCount()
    return PluginsState(
        lists = store.lists.map { PluginList(it, listed[it]?.size) },
        installed = installed,
        available = found.filter {
            lang == null || it.plugin.lang == lang
        },
        languageCounts = langs.associateWith { tally[it] ?: 0 },
        selectedLanguage = lang,
        search = search,
        status = status
    )
}

private fun Locale.matchLanguage(labels: List<String>): String? {
    val names = labels.associateWith { label ->
        label.filterNot { it.category == CharCategory.FORMAT }.trim()
    }
    for (loc in listOf(this, Locale.ENGLISH)) {
        val name = getDisplayLanguage(loc)
        if (name.isEmpty()) continue
        names.entries.firstOrNull { it.value.contains(name, true) }
            ?.let { return it.key }
    }
    val tag = toLanguageTag()
    return names.entries.firstOrNull {
        it.value.equals(tag, true) || it.value.equals(language, true)
    }?.key
}

internal interface PluginActions {
    val preferences: PluginPreferences

    /**
     * Load a plugin list and save its address on success.
     *
     * @param url List address, trimmed before loading.
     */
    fun addList(url: String)

    /**
     * Forget a list while keeping plugins installed from that list.
     *
     * @param url Saved list address to remove.
     */
    fun removeList(url: String)

    /**
     * Add a plugin from a person's own file.
     *
     * @param open Action that opens a readable stream for this file.
     */
    fun addFile(open: () -> InputStream)

    /**
     * Install a listed plugin and offer to browse its source.
     *
     * @param entry List entry that supplies this plugin and revision.
     */
    fun install(entry: PluginEntry)

    /**
     * Apply a newer listed revision and report its update status.
     *
     * @param entry Listed revision for an installed plugin.
     */
    fun update(entry: PluginEntry)

    /**
     * Switch an installed plugin to its saved previous revision.
     *
     * @param plugin Installed plugin whose revision to change.
     */
    fun goBack(plugin: InstalledPlugin)

    /**
     * Remove an installed plugin and offer to restore it.
     *
     * @param plugin Installed plugin to remove.
     */
    fun uninstall(plugin: InstalledPlugin)

    /**
     * Change which available plugins appear in management results.
     *
     * @param search Name and language criteria for these results.
     */
    fun search(search: PluginSearch)

    /**
     * Check installed plugins in order until finished or offline.
     *
     * A call during an active check leaves that check running.
     *
     * @param plugins Installed plugins to check in list order.
     */
    fun check(plugins: List<InstalledPlugin>)

    /** Stop an active health check without discarding saved results. */
    fun cancelCheck()
}

internal data class PluginEntry(
    val key: SourceKey,
    val plugin: ListedPlugin
)

internal data class HealthProgress(
    val pluginName: String,
    val step: HealthStep
)
