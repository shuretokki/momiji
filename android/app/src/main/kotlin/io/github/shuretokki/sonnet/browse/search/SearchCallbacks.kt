package io.github.shuretokki.sonnet.browse.search

import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.SourceKey

internal class SearchCallbacks(
    val onSearch: (String) -> Unit,
    val onSource: (InstalledPlugin) -> Unit,
    val onNovel: (SourceKey, NovelLink) -> Unit,
    val onPeek: (SourceKey, NovelLink) -> Unit,
    val onBack: () -> Unit
)
