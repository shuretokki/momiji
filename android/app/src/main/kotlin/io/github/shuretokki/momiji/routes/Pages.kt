package io.github.shuretokki.momiji.routes

import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.source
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
    val cover: String?,
    val kind: TitleKind? = null,
    /** Restore Home cover motion after Android recreates this route. */
    val fromHomeCover: Boolean = false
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
 * Carry a listed title's name, cover, and kind into its detail route.
 *
 * @param source Key of a plugin that serves this novel.
 * @return Detail route with a kind if this link or plugin supplies one.
 */
internal fun NovelLink.page(source: SourceKey) =
    NovelPage(source, path, name, cover, kind ?: defaultKind)
