package io.github.shuretokki.sonnet.navigation

import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.plugin.SourceKey
import kotlinx.serialization.Serializable

@Serializable
data object Home : NavKey

@Serializable
data object Browse : NavKey

@Serializable
data object Library : NavKey

@Serializable
data object Settings : NavKey

@Serializable
data object AppearancePage : NavKey

@Serializable
data object ReaderSettingsPage : NavKey

@Serializable
data object PluginsPage : NavKey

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
data class SearchPage(val term: String) : NavKey

@Serializable
internal data class ShelfPage(val kind: ShelfKind) : NavKey

@Serializable
data class NovelPage(
    val source: SourceKey,
    val path: String,
    val name: String,
    val cover: String?
) : NavKey

@Serializable
internal data class ReadPage(
    val novel: NovelPage,
    val place: ReadingPlace
) : NavKey
