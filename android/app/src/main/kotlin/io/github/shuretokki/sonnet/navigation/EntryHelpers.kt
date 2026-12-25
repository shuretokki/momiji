package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shuretokki.sonnet.SonnetApplication
import io.github.shuretokki.sonnet.design.LocalSourceIcon
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.pluginStore

internal fun InstalledPlugin.page(term: String = "") =
    SourcePage(SourceKey(listUrl, id), name, term)

internal fun NovelLink.page(source: SourceKey) =
    NovelPage(source, path, name, cover)

@Composable
internal fun WithSourceIcon(
    plugin: InstalledPlugin?,
    content: @Composable () -> Unit
) = CompositionLocalProvider(
    LocalSourceIcon provides plugin?.iconUrl,
    content = content
)

internal fun PluginStore.find(key: SourceKey) =
    installed.find { it.listUrl == key.listUrl && it.id == key.id }

@Composable
internal fun installedPlugins() = sonnetApp().pluginStore.data
    .collectAsStateWithLifecycle(null).value

@Composable
@ReadOnlyComposable
internal fun sonnetApp() =
    LocalContext.current.applicationContext as SonnetApplication
