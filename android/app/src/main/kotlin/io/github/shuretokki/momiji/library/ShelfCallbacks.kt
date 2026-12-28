package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.routes.NovelPage

/**
 * Give shelf content navigation and record actions from its host.
 *
 * @property onNovel Open a novel's page and chapter list.
 * @property onRead Resume from a record's reading place if available.
 * @property onHold Open actions for a saved or started novel.
 * @property onList Open a full list for this shelf kind.
 */
internal class ShelfCallbacks(
    val onNovel: (NovelPage) -> Unit,
    val onRead: (NovelRecord) -> Unit,
    val onHold: (NovelRecord) -> Unit,
    val onList: (ShelfKind) -> Unit
)
