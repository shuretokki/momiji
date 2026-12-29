package io.github.shuretokki.momiji.reader

import io.github.shuretokki.momiji.plugin.ChapterPath

/**
 * Measure one visible chapter at a time on a reader's UI thread.
 *
 * @param elapsedRealtime Supplies monotonic time in milliseconds.
 * @param save Receives each completed interval in milliseconds.
 */
internal class ReadingDuration(
    private val elapsedRealtime: () -> Long,
    private val save: (Long) -> Unit
) {
    private var active: Interval? = null

    /**
     * Update chapter visibility and save any interval that ends.
     *
     * If another surface owns an interval, ignore a stop request.
     *
     * @param surface Identity of a composed chapter surface.
     * @param path Visible chapter, or null if no chapter is visible.
     */
    fun setVisibleChapter(surface: Any, path: ChapterPath?) {
        val old = active
        if (old != null && old.surface === surface) {
            if (old.path == path) return
        } else if (path == null) {
            return
        }
        val now = elapsedRealtime()
        active = path?.let { Interval(surface, it, now) }
        if (old != null && now > old.startedAt) {
            save(now - old.startedAt)
        }
    }

    private class Interval(
        val surface: Any,
        val path: ChapterPath,
        val startedAt: Long
    )
}
