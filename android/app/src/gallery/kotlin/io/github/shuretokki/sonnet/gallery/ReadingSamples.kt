package io.github.shuretokki.sonnet.gallery

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.shuretokki.sonnet.design.FontSetting
import io.github.shuretokki.sonnet.design.SettingGroup
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.reader.Backgrounds
import io.github.shuretokki.sonnet.reader.ReaderSettings

internal val readingSamples = listOf(
    Sample(
        "Backgrounds",
        "Page and text colors for reading. The last one is a " +
            "person's own pair."
    ) {
        var settings by remember { mutableStateOf(ReaderSettings()) }
        Backgrounds(
            settings,
            SonnetTheme.colors,
            onEdit = { edit -> settings = edit(settings) }
        )
    },
    Sample(
        "FontSetting",
        "Any place that offers a font. Each name shows its own letters."
    ) {
        var settings by remember { mutableStateOf(ReaderSettings()) }
        SettingGroup("Text") {
            FontSetting(settings.font, forInterface = false) {
                settings = settings.copy(font = it)
            }
        }
    }
)
