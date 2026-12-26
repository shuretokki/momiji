package io.github.shuretokki.sonnet.plugin

import android.content.Context
import androidx.javascriptengine.IsolateTerminatedException
import io.github.shuretokki.sonnet.verify.SiteAccount
import io.github.shuretokki.sonnet.verify.openAccount
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Serializable
data class SourceKey(val listUrl: String, val id: String) {
    /** Name one novel's cover. Two sources can use equal paths. */
    fun coverKey(path: String) = "$listUrl $id $path"

    /** Name one plugin's own web view profile. */
    internal val profile get() = "$listUrl $id"
}

internal val InstalledPlugin.source get() = SourceKey(listUrl, id)

class Sources(
    context: Context,
    private val pageLoader: PageLoader,
    private val pluginLibrary: PluginLibrary,
    io: CoroutineDispatcher = Dispatchers.IO
) {
    private val app = context.applicationContext
    private val store = app.pluginStore.data
    private val lock = Mutex()
    private val opened = mutableMapOf<SourceRevision, PluginSource>()
    private var sandbox: PluginSandbox? = null

    init {
        val _ = CoroutineScope(io).launch {
            store.collect { val _ = lock.withLock { prune() } }
        }
    }

    suspend fun <T> use(
        key: SourceKey,
        block: suspend (PluginSource) -> T
    ): T = use(key, block, retry = true)

    private suspend fun <T> use(
        key: SourceKey,
        block: suspend (PluginSource) -> T,
        retry: Boolean
    ): T {
        val src = lock.withLock { source(key) }
        val err = try {
            return block(src)
        } catch (e: IsolateTerminatedException) {
            e
        } catch (e: SourceBroken) {
            if (e.cause !is IsolateTerminatedException) throw e
            e
        }
        lock.withLock { if (src in opened.values) reset() }
        return if (retry) use(key, block, retry = false) else throw err
    }

    private fun reset() {
        opened.retain(emptySet())
        sandbox?.close()
        sandbox = null
    }

    private suspend fun source(key: SourceKey): PluginSource {
        val rev = prune().firstOrNull { it.key == key }
            ?: throw SourceBroken("Plugin is no longer installed")
        return opened.getOrPut(rev) {
            val conn = sandbox ?: PluginSandbox.connect(app, pageLoader)
                .also { sandbox = it }
            conn.open(
                pluginLibrary.readCode(rev.revision),
                rev.hosts,
                rev.settings,
                rev.account()
            )
        }
    }

    private suspend fun prune() =
        store.first().revisions().also(opened::retain)
}

internal data class SourceRevision(
    val key: SourceKey,
    val revision: Revision,
    val hosts: HostRules,
    val settings: Map<String, SettingValue> = emptyMap()
)

private suspend fun SourceRevision.account(): SiteAccount? {
    val site = hosts.site.toHttpUrlOrNull()
        ?.takeIf { hosts.signedIn }
    return site?.let { openAccount(key.profile, it) }
}

internal fun PluginStore.revisions() = installed.map {
    SourceRevision(
        it.source,
        it.current,
        it.hosts,
        it.settings
    )
}.toSet()

internal fun <T : AutoCloseable> MutableMap<SourceRevision, T>.retain(
    installed: Set<SourceRevision>
) {
    for (rev in keys - installed) remove(rev)?.close()
}
