package io.github.shuretokki.momiji.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import coil3.compose.AsyncImage

/**
 * Show a plugin picture or its first character until a picture loads.
 *
 * @param name Plugin name used for a placeholder.
 * @param url Location of this plugin's picture.
 * @param modifier Layout for this icon.
 */
@Composable
internal fun PluginIcon(
    name: String,
    url: String,
    modifier: Modifier = Modifier
) = Box(
    modifier.clip(MomijiTheme.shapes.medium)
        .background(MomijiTheme.colors.raised),
    Alignment.Center
) {
    var loaded by remember(url) { mutableStateOf(false) }
    if (!loaded) {
        Text(
            name.take(1),
            color = MomijiTheme.colors.textSoft,
            style = MomijiTheme.text.label
        )
    }
    AsyncImage(
        url,
        null,
        Modifier.fillMaxSize(),
        onSuccess = { loaded = true }
    )
}
