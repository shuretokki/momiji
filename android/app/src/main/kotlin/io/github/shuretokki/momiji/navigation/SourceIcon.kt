package io.github.shuretokki.momiji.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.source.LocalSourceIcon

/**
 * Supply a source icon for page content and host approval dialogs.
 *
 * @param plugin Installed source, or null to supply no icon URL.
 * @param content Page content that can read this icon URL.
 */
@Composable
internal fun WithSourceIcon(
    plugin: InstalledPlugin?,
    content: @Composable () -> Unit
) = CompositionLocalProvider(
    LocalSourceIcon provides plugin?.iconUrl,
    content = content
)
