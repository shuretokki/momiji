package io.github.shuretokki.sonnet.plugin

import androidx.javascriptengine.JavaScriptIsolate
import kotlinx.coroutines.guava.await
import kotlinx.serialization.json.Json

private val calls = Json { classDiscriminator = "name" }

internal class PluginChannel(private val isolate: JavaScriptIsolate) :
    AutoCloseable {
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

    suspend fun start(call: PluginCall) {
        val text = Json.encodeToString(calls.encodeToString(call))
        execute("sonnet.start($text)")
    }

    suspend fun next(): String =
        isolate.evaluateJavaScriptAsync("sonnet.next()").await()

    suspend fun reply(id: Int, payload: String) {
        val text = Json.encodeToString(payload)
        execute("sonnet.reply($id, $text)")
    }

    suspend fun wake(id: Int) = execute("sonnet.wake($id)")

    private suspend fun execute(code: String) {
        val _ = isolate.evaluateJavaScriptAsync(code).await()
    }

    override fun close() = isolate.close()
}
