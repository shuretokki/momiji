package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shuretokki.sonnet.plugin.pluginStore
import io.github.shuretokki.sonnet.runtime.SonnetApplication

/**
 * Observe stored plugins while this composition's lifecycle is active.
 *
 * @return Plugin store snapshot, or null until a value arrives.
 */
@Composable
internal fun installedPlugins() = sonnetApp().pluginStore.data
    .collectAsStateWithLifecycle(null).value

/**
 * Access Sonnet's shared services from an app composition.
 *
 * @return Sonnet application behind this composition's Android context.
 */
@Composable
@ReadOnlyComposable
internal fun sonnetApp() =
    LocalContext.current.applicationContext as SonnetApplication
