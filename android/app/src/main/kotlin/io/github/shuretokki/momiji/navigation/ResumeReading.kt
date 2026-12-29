package io.github.shuretokki.momiji.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.routes.NovelPage

/**
 * Open a title at its saved chapter and position.
 *
 * If a title has no saved place, keep this page on top.
 *
 * @receiver Stack that receives this reader route.
 * @param novel Title with a saved reading place, if any.
 */
internal fun NavBackStack<NavKey>.resumeReading(novel: NovelRecord) {
    novel.place?.let { resumeReading(novel.page(), it) }
}

/**
 * Open a reader that checks shelf progress at startup.
 *
 * @receiver Stack that receives this reader route.
 * @param novel Title and source to open.
 * @param place Fallback position if shelf progress is unavailable.
 */
internal fun NavBackStack<NavKey>.resumeReading(
    novel: NovelPage,
    place: ReadingPlace
) = open(ReadPage(novel, place, resumeFromShelf = true))
