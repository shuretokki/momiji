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
 * @property source Key that selects an installed plugin.
 * @property name Plugin name for display.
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

/**
 * Prepare a route to a plugin's catalog with its display name.
 *
 * @param term Initial search text, or empty to show an unfiltered page.
 * @return Navigation key for this plugin's catalog.
 */
internal fun InstalledPlugin.page(term: String = "") =
    SourcePage(source, name, term)

/**
 * Carry a novel link's name and cover into its detail route.
 *
 * @param source Key of a plugin that serves this novel.
 * @return Navigation key for this novel's detail page.
 */
internal fun NovelLink.page(source: SourceKey) =
    NovelPage(source, path, name, cover)
