package io.github.shuretokki.reader

import io.github.shuretokki.reader.shared.Novel
import kotlinx.serialization.json.Json

/**
 * Read a novel that comes from a source, a file or sync.
 *
 * @param text Untrusted JSON text.
 * @return The novel, or a failure when a field does not match the
 *   shared schema.
 */
fun parseNovel(text: String): Result<Novel> =
    runCatching { Json.decodeFromString<Novel>(text) }
