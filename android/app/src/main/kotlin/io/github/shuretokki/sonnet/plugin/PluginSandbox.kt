package io.github.shuretokki.sonnet.plugin

import android.content.Context
import androidx.javascriptengine.IsolateStartupParameters
import androidx.javascriptengine.JavaScriptIsolate
import androidx.javascriptengine.JavaScriptSandbox
import kotlinx.coroutines.guava.await

private const val HOST_FILE = "plugin-host.js"
private const val HEAP_LIMIT_BYTES = 128L * 1024 * 1024

private val NEEDED_FEATURES =
    listOf(
        JavaScriptSandbox.JS_FEATURE_PROMISE_RETURN,
        JavaScriptSandbox.JS_FEATURE_EVALUATE_WITHOUT_TRANSACTION_LIMIT
    )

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
     * @param code Compiled plugin text.
     * @return Runner that the caller must close.
     */
    suspend fun open(code: String): PluginRunner {
        val isolate = createIsolate()
        isolate.evaluateJavaScriptAsync("$host;''").await()
        return PluginRunner(isolate, pages).apply { load(code) }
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
         * Connect to the sandbox.
         *
         * @param context Any context of this app.
         * @param pages Loader for pages that plugins ask for.
         * @return Sandbox that the caller must close.
         * @throws PluginException If this device's WebView is too old.
         */
        suspend fun connect(
            context: Context,
            pages: PageLoader
        ): PluginSandbox {
            if (!JavaScriptSandbox.isSupported()) {
                throw PluginException("This WebView has no sandbox")
            }
            val sandbox =
                JavaScriptSandbox
                    .createConnectedInstanceAsync(context)
                    .await()
            val missing =
                NEEDED_FEATURES.filterNot(
                    sandbox::isFeatureSupported
                )
            if (missing.isNotEmpty()) {
                sandbox.close()
                throw PluginException("This WebView lacks $missing")
            }
            val host =
                context.assets
                    .open(HOST_FILE)
                    .bufferedReader()
                    .use { it.readText() }
            return PluginSandbox(sandbox, host, pages)
        }
    }
}
