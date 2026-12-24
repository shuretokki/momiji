package io.github.shuretokki.sonnet.plugin

import androidx.javascriptengine.JavaScriptIsolate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

private const val CALL_TIMEOUT_MS = 45_000L

private val messages =
    Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
    }
private val calls = Json { classDiscriminator = "name" }

/** One loaded plugin. Run one call at a time. */
class PluginRunner internal constructor(
    private val isolate: JavaScriptIsolate,
    private val pages: PageLoader
) : AutoCloseable {
    internal suspend fun load(code: String) {
        execute(
            "sonnet.load(function(require,module,exports){$code\n})"
        )
    }

    /**
     * Run one plugin function.
     *
     * @param call Function and its arguments.
     * @return Value that the plugin returned.
     * @throws PluginException If the plugin fails.
     */
    suspend fun run(call: PluginCall): JsonElement =
        withTimeout(CALL_TIMEOUT_MS) {
            val text = calls.encodeToString(call)
            execute("sonnet.start(${quote(text)})")
            coroutineScope {
                val value = receive()
                coroutineContext.cancelChildren()
                value
            }
        }

    private suspend fun CoroutineScope.receive(): JsonElement {
        while (true) {
            val text = evaluate("sonnet.next()")
            when (
                val message =
                    messages.decodeFromString<PluginMessage>(text)
            ) {
                is PluginMessage.Fetch -> launch { answer(message) }

                is PluginMessage.Sleep -> launch { sleep(message) }

                is PluginMessage.Done -> return message.value

                is PluginMessage.Failure ->
                    throw PluginException(message.message)
            }
        }
    }

    private suspend fun answer(request: PluginMessage.Fetch) {
        val reply =
            pages.load(request).fold(
                { Json.encodeToString(it) },
                { Json.encodeToString(PageError(it.toString())) }
            )
        execute("sonnet.reply(${request.id}, ${quote(reply)})")
    }

    private suspend fun sleep(timer: PluginMessage.Sleep) {
        delay(timer.ms)
        execute("sonnet.wake(${timer.id})")
    }

    private suspend fun execute(code: String) {
        val _ = evaluate(code)
    }

    private suspend fun evaluate(code: String): String =
        isolate.evaluateJavaScriptAsync(code).await()

    private fun quote(text: String) = Json.encodeToString(text)

    override fun close() = isolate.close()
}
