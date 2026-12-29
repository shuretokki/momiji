package io.github.shuretokki.momiji.update

import io.github.shuretokki.momiji.plugin.HostCheck
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

private const val REPO = "shuretokki/momiji"
private const val LATEST =
    "https://api.github.com/repos/$REPO/releases/latest"
private const val METADATA_LIMIT_BYTES = 1_048_576L
private const val APK_LIMIT_BYTES = 200_000_000L
private const val HTTPS_PORT = 443
private const val CHECK_TIMEOUT_SEC = 20L
private const val DOWNLOAD_TIMEOUT_SEC = 600L
private val hosts = setOf(
    "api.github.com",
    "github.com",
    "release-assets.githubusercontent.com"
)
private val github = HostCheck {
    if (!it.isHttps || it.host !in hosts || it.port != HTTPS_PORT) {
        throw IOException("Unexpected update host")
    }
}

private val json = Json { ignoreUnknownKeys = true }
private val digestPattern = Regex("sha256:[a-f0-9]{64}")
private val versionPattern =
    Regex("""(0|[1-9]\d*)\.(0|[1-9]\d?)\.(0|[1-9]\d?)""")

@Serializable
private data class Release(
    @SerialName("tag_name") val tag: String,
    val draft: Boolean,
    val prerelease: Boolean,
    val assets: List<Asset>
)

@Serializable
private data class Asset(
    val name: String,
    val size: Long,
    val state: String,
    val digest: String? = null
)

internal data class Update(
    val version: String,
    val name: String,
    val size: Long,
    val digest: String
) {
    val code = versionCode(version).toLong()
}

/**
 * Select a published package for this edition only.
 *
 * @param text GitHub release metadata.
 * @param installed Current Android version code.
 * @param offline Whether this install includes translation.
 * @return A newer package or null if already current.
 */
internal fun selectUpdate(
    text: String,
    installed: Int,
    offline: Boolean
): Update? {
    val release = json.decodeFromString<Release>(text)
    require(!release.draft && !release.prerelease)
    require(release.tag.startsWith("v"))
    val version = release.tag.removePrefix("v")
    require(versionPattern.matches(version))
    if (versionCode(version) <= installed) return null
    val suffix = if (offline) "-offline" else ""
    val name = "momiji-$version$suffix.apk"
    val file =
        requireNotNull(release.assets.singleOrNull { it.name == name })
    val digest = requireNotNull(file.digest)
    require(file.state == "uploaded")
    require(file.size in 1..APK_LIMIT_BYTES)
    require(digestPattern.matches(digest))
    return Update(version, name, file.size, digest)
}

private const val VERSION_BASE = 100

private fun versionCode(version: String): Int {
    val parts = version.split('.')
    val code = parts.fold(0L) { acc, part ->
        acc * VERSION_BASE + part.toInt()
    }
    require(code in 0 until Int.MAX_VALUE.toLong())
    return code.toInt() + 1
}

/**
 * Read a bounded description without requesting any APK.
 *
 * @return GitHub metadata for a stable release.
 */
internal fun OkHttpClient.latestRelease(): String =
    request(LATEST, CHECK_TIMEOUT_SEC).fetch().use { response ->
        if (response.body.source().request(METADATA_LIMIT_BYTES + 1)) {
            throw IOException("Oversized release")
        }
        response.body.string()
    }

private fun OkHttpClient.request(url: String, seconds: Long): Call {
    val request = Request.Builder().url(url)
        .tag(HostCheck::class.java, github).build()
    val call = newCall(request)
    val _ = call.timeout().timeout(seconds, TimeUnit.SECONDS)
    return call
}

private fun Call.fetch(): Response {
    val response = execute()
    if (!response.isSuccessful) {
        response.close()
        throw IOException("HTTP ${response.code}")
    }
    return response
}

/**
 * Prepare a cancellable request for a confirmed update.
 *
 * @param update Package selected for this installation.
 * @return A request to start on an IO dispatcher.
 */
internal fun OkHttpClient.updateCall(update: Update): Call {
    val url = "https://github.com/$REPO/releases/download/" +
        "v${update.version}/${update.name}"
    return request(url, DOWNLOAD_TIMEOUT_SEC)
}

/**
 * Verify downloaded bytes before exposing a package to Android.
 *
 * @param update Approved package.
 * @param file Private cache destination.
 */
internal fun Call.download(update: Update, file: File) {
    fetch().use {
        update.verifyTo(it.body.byteStream(), file) {
            if (isCanceled()) throw IOException("Cancelled")
        }
    }
}

/**
 * Check a bounded stream before offering a local file to Android.
 *
 * @param input Response body.
 * @param file Local cache target.
 * @param active Check for cancellation before each read.
 */
internal fun Update.verifyTo(
    input: InputStream,
    file: File,
    active: () -> Unit
) {
    val hash = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    file.outputStream().use { out ->
        while (true) {
            active()
            val count = input.read(buffer)
            if (count == -1) break
            total += count
            require(total <= size)
            hash.update(buffer, 0, count)
            out.write(buffer, 0, count)
        }
    }
    require(
        total == size &&
            "sha256:${hash.digest().toHexString()}" == digest
    )
}
