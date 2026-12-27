package io.github.shuretokki.sonnet.routes

import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.source
import kotlinx.serialization.Serializable

/**
 * Novels of one source.
 *
 * @property term Search to start with.
 * @property author Writer to list novels of, or empty for all.
 */
@Serializable
data class SourcePage(
    val source: SourceKey,
    val name: String,
    val term: String = "",
    val author: String = ""
) : NavKey

@Serializable
data class NovelPage(
    val source: SourceKey,
    val path: NovelPath,
    val name: String,
    val cover: String?
) : NavKey

internal fun InstalledPlugin.page(term: String = "") =
    SourcePage(source, name, term)

internal fun NovelLink.page(source: SourceKey) =
    NovelPage(source, path, name, cover)
