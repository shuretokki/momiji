package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.pluginStore
import io.github.shuretokki.sonnet.runtime.SonnetApplication
import io.github.shuretokki.sonnet.sourceui.LocalSourceIcon

@Composable
internal fun WithSourceIcon(
    plugin: InstalledPlugin?,
    content: @Composable () -> Unit
) = CompositionLocalProvider(
    LocalSourceIcon provides plugin?.iconUrl,
    content = content
)

@Composable
internal fun installedPlugins() = sonnetApp().pluginStore.data
    .collectAsStateWithLifecycle(null).value

@Composable
@ReadOnlyComposable
internal fun sonnetApp() =
    LocalContext.current.applicationContext as SonnetApplication
