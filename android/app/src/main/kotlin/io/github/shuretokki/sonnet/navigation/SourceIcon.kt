package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.source.LocalSourceIcon

@Composable
internal fun WithSourceIcon(
    plugin: InstalledPlugin?,
    content: @Composable () -> Unit
) = CompositionLocalProvider(
    LocalSourceIcon provides plugin?.iconUrl,
    content = content
)
