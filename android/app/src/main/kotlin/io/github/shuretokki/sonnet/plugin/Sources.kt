package io.github.shuretokki.sonnet.plugin

import android.content.Context
import androidx.javascriptengine.IsolateTerminatedException
import io.github.shuretokki.sonnet.verify.SiteAccount
import io.github.shuretokki.sonnet.verify.openAccount
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class Sources(
    context: Context,
    private val pageLoader: PageLoader,
    private val pluginLibrary: PluginLibrary,
    io: CoroutineDispatcher = Dispatchers.IO
) {
    private val app = context.applicationContext
    private val store = app.pluginStore.data
    private val sandboxLock = Mutex()
    private var sandbox: Deferred<PluginSandbox>? = null
    private val scope = CoroutineScope(io + SupervisorJob())
    private val starts = SourceStarts(
        scope,
        { store.first().revisions() },
        ::open
    )

    init {
        val _ = scope.launch {
            store.collect { val _ = starts.prune() }
        }
    }

    /**
     * Run work with a shared loaded instance of an installed plugin.
     *
     * Can run this work twice if its isolate terminates during a call.
     *
     * @param key Identity of a currently installed plugin.
     * @param block Work to perform without closing its shared source.
     * @return Value produced by this work.
     */
    suspend fun <T> use(
        key: SourceKey,
        block: suspend (PluginSource) -> T
    ): T = use(key, block, retry = true)

    private suspend fun <T> use(
        key: SourceKey,
        block: suspend (PluginSource) -> T,
        retry: Boolean
    ): T {
        val src = starts.source(key)
        val err = try {
            return block(src)
        } catch (e: IsolateTerminatedException) {
            e
        } catch (e: SourceBroken) {
            if (e.cause !is IsolateTerminatedException) throw e
            e
        }
        starts.resetIfOpen(src, ::reset)
        return if (retry) use(key, block, retry = false) else throw err
    }

    private suspend fun reset() = sandboxLock.withLock {
        sandbox?.await()?.close()
        sandbox = null
    }

    private suspend fun open(rev: SourceRevision): PluginSource {
        // a failed connection must not serve a later start.
        val conn = sandboxLock.withLock {
            sandbox?.takeUnless { it.isCancelled }
                ?: scope.async { connect() }.also { sandbox = it }
        }.await()
        return conn.open(
            pluginLibrary.readCode(rev.revision),
            rev.hosts,
            rev.settings,
            rev.account()
        )
    }

    private suspend fun connect() =
        withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
            PluginSandbox.connect(app, pageLoader)
        } ?: throw SandboxMissing("Sandbox connection timed out")
}

private const val CONNECT_TIMEOUT_MS = 30_000L

@Serializable
data class SourceKey(val listUrl: String, val id: String) {
    /** Name one plugin's own web view profile. */
    internal val profile get() = "$listUrl $id"

    /**
     * Scope cover keys by source because two sources can share a path.
     *
     * @param path Novel identifier within this source.
     * @return Cover key containing this source identity and novel path.
     */
    fun coverKey(path: NovelPath) = "$listUrl $id ${path.text}"
}

internal val InstalledPlugin.source get() = SourceKey(listUrl, id)

internal data class SourceRevision(
    val key: SourceKey,
    val revision: Revision,
    val hosts: HostRules,
    val settings: Map<String, SettingValue> = emptyMap()
)

private suspend fun SourceRevision.account(): SiteAccount? {
    val site = hosts.site.text.toHttpUrlOrNull()
        ?.takeIf { hosts.signedIn }
    return site?.let { openAccount(key.profile, it) }
}

/**
 * List which installed revisions can supply a loaded source.
 *
 * @return Revision keys with host rules and settings, or an empty set
 *     when no plugin is installed.
 */
internal fun PluginStore.revisions() = installed.map {
    SourceRevision(
        it.source,
        it.current,
        it.hosts,
        it.settings
    )
}.toSet()

/**
 * Close and remove open sources whose revisions are obsolete.
 *
 * @param installed Revision keys to keep open, empty to close all.
 */
internal fun <T : AutoCloseable> MutableMap<SourceRevision, T>.retain(
    installed: Set<SourceRevision>
) {
    for (rev in keys - installed) remove(rev)?.close()
}
