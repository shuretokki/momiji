package io.github.shuretokki.momiji.plugin

import androidx.javascriptengine.JavaScriptException
import io.github.shuretokki.momiji.verify.SiteAccount
import io.github.shuretokki.momiji.verify.VerificationCookies
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Run one call at a time for a loaded plugin.
 *
 * @param channel Bridge to this plugin's running isolate.
 * @param pages Fetches pages requested during each call.
 * @param rules Host permissions for this loaded revision.
 * @param account Sign-in to share with this plugin, or null for none.
 */
internal class PluginRunner(
    private val channel: PluginChannel,
    private val pages: PageLoader,
    private val rules: HostRules,
    account: SiteAccount? = null
) : AutoCloseable {
    internal val cookies = VerificationCookies(account)
    private val client = pages.newPluginClient(cookies)
    private val mutex = Mutex()

    /**
     * Run one source operation with host permissions and a time limit.
     *
     * Calls on this runner wait for one another. Approval requests
     * take precedence over a result or a plugin failure.
     *
     * @param call Operation and arguments to send to this plugin.
     * @param decode Reads a success reply with this call's host rules.
     * @return Decoded value, including any empty value from [decode].
     * @throws PluginException If this call fails or needs user action.
     */
    suspend fun <T> run(
        call: PluginCall,
        decode: (JsonElement, CallHosts) -> T
    ): T = mutex.withLock {
        val hosts = CallHosts(rules)
        val res = try {
            val json = withTimeoutOrNull(CALL_TIMEOUT_MS) {
                channel.start(call)
                coroutineScope {
                    val value = receive(hosts)
                    coroutineContext.cancelChildren()
                    value
                }
            } ?: throw SiteFailed("Plugin call timed out")
            Result.success(decode(json, hosts))
        } catch (e: PluginException) {
            Result.failure(e)
        } catch (e: JavaScriptException) {
            Result.failure(SourceBroken("Plugin call failed", e))
        } catch (e: SerializationException) {
            Result.failure(SourceBroken("Plugin call failed", e))
        }
        hosts.requireApproval()
        res.getOrThrow()
    }

    private suspend fun CoroutineScope.receive(
        hosts: CallHosts
    ): JsonElement {
        while (true) {
            val text = channel.next()
            when (
                val message =
                    messages.decodeFromString<PluginMessage>(text)
            ) {
                is PluginMessage.Fetch -> {
                    val allow = hosts.allows(message.url)
                    val _ = launch {
                        answer(message, hosts, allow)
                    }
                }

                is PluginMessage.Sleep -> {
                    val _ = launch { sleep(message) }
                }

                is PluginMessage.Done -> return message.value

                is PluginMessage.Failure ->
                    throw message.toException(rules, cookies)
            }
        }
    }

    private suspend fun answer(
        request: PluginMessage.Fetch,
        hosts: CallHosts,
        allowed: Boolean
    ) {
        val page = if (allowed) {
            pages.load(request, client, hosts.check)
        } else {
            Result.failure(IOException("Blocked plugin host"))
        }
        page.getOrNull()?.challengeFailure()?.let {
            throw it.toException(rules, cookies)
        }
        val reply = page.fold({ Json.encodeToString(it) }) { e ->
            Json.encodeToString(
                PageError(e.message ?: "Page load failed")
            )
        }
        channel.reply(request.id, reply)
    }

    private suspend fun sleep(timer: PluginMessage.Sleep) {
        delay(timer.ms)
        channel.wake(timer.id)
    }

    override fun close() = channel.close()
}

private const val CALL_TIMEOUT_MS = 45_000L

private val messages =
    Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
    }
