package io.github.shuretokki.sonnet.plugin

import io.github.shuretokki.sonnet.verify.VerificationCookies
import io.github.shuretokki.sonnet.verify.parseVerificationUrl
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl

@Serializable
sealed interface PluginMessage {
    @Serializable
    @SerialName("fetch")
    data class Fetch(
        val id: Int,
        val url: String,
        val method: String,
        val headers: Map<String, String>,
        val body: String?
    ) : PluginMessage

    @Serializable
    @SerialName("sleep")
    data class Sleep(val id: Int, val ms: Long) : PluginMessage

    @Serializable
    @SerialName("done")
    data class Done(val value: JsonElement) : PluginMessage

    @Serializable
    @SerialName("error")
    data class Failure(
        val code: String = "broken",
        val message: String,
        val url: String? = null
    ) : PluginMessage
}

@Serializable
sealed interface PluginCall {
    @Serializable
    @SerialName("pictureHeaders")
    data object PictureHeaders : PluginCall

    @Serializable
    @SerialName("filters")
    data object Filters : PluginCall

    @Serializable
    @SerialName("settings")
    data object Settings : PluginCall

    @Serializable
    @SerialName("details")
    data object Details : PluginCall

    @Serializable
    @SerialName("popularNovels")
    data class Popular(
        val page: Int,
        val latest: Boolean,
        val filters: JsonObject? = null
    ) : PluginCall

    @Serializable
    @SerialName("searchNovels")
    data class Search(val term: String, val page: Int) : PluginCall

    @Serializable
    @SerialName("parseNovel")
    data class Novel(val path: String) : PluginCall

    @Serializable
    @SerialName("parsePage")
    data class Chapters(val path: String, val page: String) : PluginCall

    @Serializable
    @SerialName("parseChapter")
    data class Chapter(val path: String) : PluginCall
}

@Serializable
data class Page(
    val status: Int,
    val url: String,
    val headers: Map<String, String>,
    val body: String
)

@Serializable
data class PageError(val error: String)

sealed class PluginException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class HostApprovalNeeded(val hosts: Set<String>) :
    PluginException("Approve hosts ${hosts.joinToString()}")

/** Report a browser check. [refused] means a person already did it. */
class ChallengeNeeded internal constructor(
    message: String,
    url: HttpUrl,
    val refused: Boolean = false,
    internal val profile: String? = null,
    internal val onVerified: () -> Unit
) : PluginException(message) {
    val url = url.also { require(it.isHttps) }
}

class SiteFailed(message: String, cause: Throwable? = null) :
    PluginException(message, cause)

/** Report a failed plugin. [note] holds its own words for a person. */
class SourceBroken(
    message: String,
    cause: Throwable? = null,
    val note: String? = null
) : PluginException(message, cause)

class SandboxMissing(message: String, cause: Throwable? = null) :
    PluginException(message, cause)

internal fun Page.challengeFailure(): PluginMessage.Failure? {
    val found = headers.any { (name, value) ->
        name.equals("cf-mitigated", true) && value == "challenge"
    }
    if (!found) return null
    return PluginMessage.Failure(
        "challenge",
        "Browser check needed",
        url
    )
}

internal fun PluginMessage.Failure.toException(
    rules: HostRules,
    cookies: VerificationCookies
): PluginException = when (code) {
    "challenge" -> {
        val url = url?.let(::parseVerificationUrl)
            ?.takeIf { rules.check(it) == HostAccess.Allowed }
        if (url == null) {
            SiteFailed(message)
        } else {
            ChallengeNeeded(
                message,
                url,
                cookies.isVerified(url),
                cookies.profileFor(url)
            ) { cookies.allowOrigin(url) }
        }
    }

    "http", "network" -> SiteFailed(message)

    "stated" -> SourceBroken(message, note = message)

    else -> SourceBroken(message)
}
