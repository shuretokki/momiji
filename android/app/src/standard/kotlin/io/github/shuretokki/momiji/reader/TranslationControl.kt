package io.github.shuretokki.momiji.reader

import androidx.compose.runtime.Composable

internal val canTranslate: (ReadyChapter) -> Boolean = { false }

internal val TranslationControl:
    @Composable (Spot, ReaderSettings, ReaderLinks) -> Unit =
    { _, _, _ -> }
