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

/**
 * Report a site that asks for a browser check before serving a page.
 *
 * @param message Error text from this source call.
 * @param url HTTPS address where a browser check may run.
 * @property refused Whether this origin already has a verified session.
 * @property profile Account profile to use, or null for a shared
 *     profile.
 * @property onVerified Action that records successful verification.
 */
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

/**
 * Report a plugin failure with optional text to show a person.
 *
 * @param message Description of this failure.
 * @param cause Underlying error, or null when none is known.
 * @property note Plugin's own message, or null to use a generic
 *     message.
 */
class SourceBroken(
    message: String,
    cause: Throwable? = null,
    val note: String? = null
) : PluginException(message, cause)

class SandboxMissing(message: String, cause: Throwable? = null) :
    PluginException(message, cause)

/**
 * Recognize a browser check explicitly marked by a site's response.
 *
 * @return Failure with this page's address, or null without a marker.
 */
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

/**
 * Convert a plugin failure to an error that a screen can act on.
 *
 * Without an allowed verification address, a browser check counts as
 * a site failure.
 *
 * @param rules Host permissions for this source.
 * @param cookies Verification state and account profile for this call.
 * @return Error describing a browser check, site or plugin failure.
 */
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
