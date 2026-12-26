package io.github.shuretokki.sonnet.library

import io.github.shuretokki.sonnet.routes.NovelPage

internal class ShelfCallbacks(
    val onNovel: (NovelPage) -> Unit,
    val onRead: (NovelRecord) -> Unit,
    val onHold: (NovelRecord) -> Unit,
    val onList: (ShelfKind) -> Unit
)
