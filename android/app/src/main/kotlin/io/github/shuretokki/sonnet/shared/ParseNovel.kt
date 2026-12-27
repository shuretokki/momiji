package io.github.shuretokki.sonnet.shared

import kotlinx.serialization.json.Json

/**
 * Read a novel that comes from a source, a file or sync.
 *
 * @param text Untrusted JSON text.
 * @return A novel, or a failure when JSON violates our shared schema.
 */
fun parseNovel(text: String): Result<Novel> = try {
    Result.success(Json.decodeFromString<Novel>(text))
} catch (e: IllegalArgumentException) {
    Result.failure(e)
}
