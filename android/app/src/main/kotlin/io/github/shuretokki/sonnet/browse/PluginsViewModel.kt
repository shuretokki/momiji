package io.github.shuretokki.sonnet.browse

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.ListedPlugin
import io.github.shuretokki.sonnet.plugin.PluginLibrary
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.SourceKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val KEEP_STATE_MS = 5_000L

internal enum class PluginNotice(@StringRes val text: Int) {
    Unreachable(R.string.plugins_unreachable),
    InvalidList(R.string.plugins_invalid_list),
    CodeChanged(R.string.plugins_code_changed)
}

internal data class PluginEntry(
    val key: SourceKey,
    val plugin: ListedPlugin
)

internal data class PluginRow(
    val plugin: InstalledPlugin,
    val latest: PluginEntry?
) {
    val hasUpdate
        get() = latest != null &&
            latest.plugin.version != plugin.current.version
}

internal data class PluginSearch(
    val term: String = "",
    val language: String? = null
)

internal data class PluginStatus(
    val busy: Boolean = false,
    val notice: PluginNotice? = null
)

internal data class PluginsState(
    val lists: List<String> = emptyList(),
    val installed: List<PluginRow> = emptyList(),
    val available: List<PluginEntry> = emptyList(),
    val languages: List<String> = emptyList(),
    val search: PluginSearch = PluginSearch(),
    val status: PluginStatus = PluginStatus()
)

internal interface PluginActions {
    fun addList(url: String)

    fun removeList(url: String)

    fun install(entry: PluginEntry)

    fun update(entry: PluginEntry)

    fun goBack(plugin: InstalledPlugin)

    fun uninstall(plugin: InstalledPlugin)

    fun search(search: PluginSearch)
}

internal class PluginsViewModel(
    private val library: PluginLibrary,
    store: Flow<PluginStore>
) : ViewModel(),
    PluginActions {
    private val listed =
        MutableStateFlow(emptyMap<String, List<ListedPlugin>>())
    private val search = MutableStateFlow(PluginSearch())
    private val status = MutableStateFlow(PluginStatus())

    val state: StateFlow<PluginsState> =
        combine(store, listed, search, status, ::pluginsState).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(KEEP_STATE_MS),
            PluginsState()
        )

    init {
        val _ = viewModelScope.launch {
            store.map { it.lists }.distinctUntilChanged().collect {
                for (url in it - listed.value.keys) load(url)
            }
        }
    }

    override fun addList(url: String) = run {
        val address = url.trim()
        val entries = library.loadList(address)
        listed.update { it + (address to entries) }
        val _ = library.addList(address)
        null
    }

    override fun removeList(url: String) = run {
        val _ = library.removeList(url)
        listed.update { it - url }
        null
    }

    override fun install(entry: PluginEntry) = run {
        val _ = library.install(entry.key.listUrl, entry.plugin)
        null
    }

    override fun update(entry: PluginEntry) = run {
        val res = library.update(entry.key.listUrl, entry.plugin)
        PluginNotice.CodeChanged.takeIf { res.sameVersion }
    }

    override fun goBack(plugin: InstalledPlugin) = run {
        val _ = library.goBack(plugin.listUrl, plugin.id)
        null
    }

    override fun uninstall(plugin: InstalledPlugin) = run {
        val _ = library.uninstall(plugin.listUrl, plugin.id)
        null
    }

    override fun search(search: PluginSearch) {
        this.search.value = search
    }

    private fun load(url: String) = run {
        val entries = library.loadList(url)
        listed.update { it + (url to entries) }
        null
    }

    private fun run(block: suspend () -> PluginNotice?) {
        val _ = viewModelScope.launch {
            status.value = PluginStatus(busy = true)
            val notice = try {
                block()
            } catch (_: IOException) {
                PluginNotice.Unreachable
            } catch (_: IllegalArgumentException) {
                PluginNotice.InvalidList
            }
            status.value = PluginStatus(notice = notice)
        }
    }
}

internal fun pluginsState(
    store: PluginStore,
    listed: Map<String, List<ListedPlugin>>,
    search: PluginSearch,
    status: PluginStatus
): PluginsState {
    val entries = store.lists.flatMap { url ->
        listed[url].orEmpty().map {
            PluginEntry(SourceKey(url, it.id), it)
        }
    }.associateBy { it.key }
    val installed = store.installed.sortedBy { it.name.lowercase() }
        .map { PluginRow(it, entries[SourceKey(it.listUrl, it.id)]) }
    val taken = store.installed.map { SourceKey(it.listUrl, it.id) }
    val term = search.term.trim()
    return PluginsState(
        lists = store.lists,
        installed = installed,
        available = (entries - taken.toSet()).values.filter {
            it.plugin.name.contains(term, ignoreCase = true) &&
                (search.language ?: it.plugin.lang) == it.plugin.lang
        },
        languages = entries.values.map { it.plugin.lang }
            .distinct().sorted(),
        search = search,
        status = status
    )
}
