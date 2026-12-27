package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.source.LocalSourceIcon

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
