package io.github.shuretokki.momiji.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shuretokki.momiji.plugin.pluginStore
import io.github.shuretokki.momiji.runtime.MomijiApplication

/**
 * Observe stored plugins while this composition's lifecycle is active.
 *
 * @return Plugin store snapshot, or null until a value arrives.
 */
@Composable
internal fun installedPlugins() = momijiApp().pluginStore.data
    .collectAsStateWithLifecycle(null).value

/**
 * Access Momiji's shared services from an app composition.
 *
 * @return Momiji application behind this composition's Android context.
 */
@Composable
@ReadOnlyComposable
internal fun momijiApp() =
    LocalContext.current.applicationContext as MomijiApplication
