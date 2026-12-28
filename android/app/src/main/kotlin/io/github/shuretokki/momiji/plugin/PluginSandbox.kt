package io.github.shuretokki.momiji.plugin

import android.content.Context
import android.os.RemoteException
import androidx.javascriptengine.IsolateStartupParameters
import androidx.javascriptengine.JavaScriptException
import androidx.javascriptengine.JavaScriptIsolate
import androidx.javascriptengine.JavaScriptSandbox
import androidx.javascriptengine.SandboxUnsupportedException
import io.github.shuretokki.momiji.verify.SiteAccount
import kotlinx.coroutines.guava.await

/**
 * Run plugin code in a process that cannot reach this app's data.
 *
 * Android allows one open sandbox for each app.
 */
class PluginSandbox
private constructor(
    private val sandbox: JavaScriptSandbox,
    private val host: String,
    private val pages: PageLoader
) : AutoCloseable {
    /**
     * Load one plugin into its own isolate.
     *
     * Close this source after use.
     *
     * @param code Compiled plugin text.
     * @param rules Specify which hosts this plugin can reach.
     * @param settings Values available during plugin construction.
     * @param account Sign-in this plugin may use, or null for none.
     * @return Loaded source that owns an isolate.
     * @throws SourceBroken If plugin code fails to load.
     */
    internal suspend fun open(
        code: String,
        rules: HostRules,
        settings: Map<String, SettingValue> = emptyMap(),
        account: SiteAccount? = null
    ): PluginSource {
        val channel = PluginChannel(createIsolate())
        var loaded = false
        try {
            channel.load(host, code, settings)
            val src = PluginSource(
                PluginRunner(channel, pages, rules, account),
                hasLatest = LATEST_OPTION in code
            )
            loaded = true
            return src
        } catch (e: JavaScriptException) {
            throw SourceBroken("Plugin could not load", e)
        } finally {
            if (!loaded) channel.close()
        }
    }

    private fun createIsolate(): JavaScriptIsolate {
        val limit =
            JavaScriptSandbox.JS_FEATURE_ISOLATE_MAX_HEAP_SIZE
        if (!sandbox.isFeatureSupported(limit)) {
            return sandbox.createIsolate()
        }
        val options = IsolateStartupParameters()
        options.maxHeapSizeBytes = HEAP_LIMIT_BYTES
        return sandbox.createIsolate(options)
    }

    override fun close() = sandbox.close()

    companion object {
        /**
         * Connect to an Android sandbox with required plugin features.
         *
         * Close this sandbox when plugin work ends.
         *
         * @param context Any context of this app.
         * @param pages Loader for pages that plugins ask for.
         * @return Open sandbox ready to load plugins.
         * @throws SandboxMissing If WebView lacks required features or
         *     refuses this connection.
         */
        suspend fun connect(
            context: Context,
            pages: PageLoader
        ): PluginSandbox {
            val sandbox = bind(context)
            var ready = false
            try {
                val missing = NEEDED_FEATURES.filterNot(
                    sandbox::isFeatureSupported
                )
                if (missing.isNotEmpty()) {
                    throw SandboxMissing("This WebView lacks $missing")
                }
                val host = context.assets.open(HOST_FILE)
                    .bufferedReader().use { it.readText() }
                val conn = PluginSandbox(sandbox, host, pages)
                ready = true
                return conn
            } finally {
                if (!ready) sandbox.close()
            }
        }

        private suspend fun bind(context: Context): JavaScriptSandbox {
            val res = try {
                Result.success(
                    JavaScriptSandbox
                        .createConnectedInstanceAsync(context)
                        .await()
                )
            } catch (e: SandboxUnsupportedException) {
                throw SandboxMissing("This WebView has no sandbox", e)
            } catch (e: RemoteException) {
                Result.failure(e)
            } catch (e: SecurityException) {
                Result.failure(e)
            }
            return res.getOrElse { e ->
                throw SandboxMissing("Cannot connect to sandbox", e)
            }
        }
    }
}

private const val HEAP_LIMIT_BYTES = 128L * 1024 * 1024
private const val HOST_FILE = "plugin-host.js"

private val NEEDED_FEATURES =
    listOf(
        JavaScriptSandbox.JS_FEATURE_PROMISE_RETURN,
        JavaScriptSandbox.JS_FEATURE_EVALUATE_WITHOUT_TRANSACTION_LIMIT
    )
