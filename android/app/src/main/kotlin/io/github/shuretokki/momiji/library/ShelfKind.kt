package io.github.shuretokki.momiji.library

import androidx.annotation.StringRes
import io.github.shuretokki.momiji.R

/**
 * Identify a full list that a shelf or a library row opens.
 *
 * @property title String resource for this shelf and its full list.
 */
internal enum class ShelfKind(@StringRes val title: Int) {
    All(R.string.all_novels),
    Reading(R.string.reading_now),
    New(R.string.new_chapters),
    Unread(R.string.up_next),
    History(R.string.history);

    /**
     * Choose records for this shelf's full list.
     *
     * Up next excludes novels with new chapters.
     *
     * @param shelf Library snapshot to filter.
     * @param today Date in days since January 1, 1970, to rank reading.
     * @return Records in this list's display order, or none if empty.
     */
    fun pick(shelf: NovelShelf, today: Long): List<NovelRecord> =
        when (this) {
            All -> shelf.saved
            Reading -> shelf.reading(today)
            New -> shelf.fresh
            Unread -> shelf.unread.filter { it.newCount <= 0 }
            History -> shelf.history
        }
}
