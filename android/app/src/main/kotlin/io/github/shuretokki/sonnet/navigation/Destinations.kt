package io.github.shuretokki.sonnet.navigation

import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.routes.NovelPage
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

@Serializable
data class SearchPage(val term: String) : NavKey

@Serializable
internal data class ShelfPage(val kind: ShelfKind) : NavKey

@Serializable
internal data class ReadPage(
    val novel: NovelPage,
    val place: ReadingPlace
) : NavKey
