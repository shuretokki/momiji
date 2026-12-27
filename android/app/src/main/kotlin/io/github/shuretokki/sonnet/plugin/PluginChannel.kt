package io.github.shuretokki.sonnet.plugin

import androidx.javascriptengine.JavaScriptIsolate
import kotlinx.coroutines.guava.await
import kotlinx.serialization.json.Json

private val calls = Json { classDiscriminator = "name" }

internal class PluginChannel(private val isolate: JavaScriptIsolate) :
    AutoCloseable {
    /**
     * Load a plugin after making its saved choices available.
     *
     * @param host JavaScript bridge code for this isolate.
     * @param code Compiled source code to load into this bridge.
     * @param settings Saved values by key, empty if none were set.
     */
    suspend fun load(
        host: String,
        code: String,
        settings: Map<String, SettingValue>
    ) {
        execute("$host;''")
        val text = Json.encodeToString(Json.encodeToString(settings))
        execute("sonnet.configure($text)")
        execute(
            "sonnet.load(function(require,module,exports){$code\n})"
        )
    }

    /**
     * Start a call and reset this channel's pending messages.
     *
     * @param call Operation and arguments for a loaded plugin.
     */
    suspend fun start(call: PluginCall) {
        val text = Json.encodeToString(calls.encodeToString(call))
        execute("sonnet.start($text)")
    }

    /**
     * Wait for another message from this plugin's active call.
     *
     * @return Encoded request, timer, result or failure.
     */
    suspend fun next(): String =
        isolate.evaluateJavaScriptAsync("sonnet.next()").await()

    /**
     * Deliver a page result to a waiting plugin request.
     *
     * @param id Request identifier supplied by this plugin.
     * @param payload Encoded page or request error.
     */
    suspend fun reply(id: Int, payload: String) {
        val text = Json.encodeToString(payload)
        execute("sonnet.reply($id, $text)")
    }

    /**
     * Resume a plugin timer after its delay has elapsed.
     *
     * @param id Timer identifier supplied by this plugin.
     */
    suspend fun wake(id: Int) = execute("sonnet.wake($id)")

    private suspend fun execute(code: String) {
        val _ = isolate.evaluateJavaScriptAsync(code).await()
    }

    override fun close() = isolate.close()
}
