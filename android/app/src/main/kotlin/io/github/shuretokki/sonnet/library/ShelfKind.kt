package io.github.shuretokki.sonnet.library

import androidx.annotation.StringRes
import io.github.shuretokki.sonnet.R

/** Full list that a shelf or a library row opens. */
internal enum class ShelfKind(@StringRes val title: Int) {
    All(R.string.all_novels),
    Reading(R.string.reading_now),
    New(R.string.new_chapters),
    Unread(R.string.not_started),
    History(R.string.history);

    fun pick(shelf: NovelShelf, today: Long): List<NovelRecord> =
        when (this) {
            All -> shelf.saved
            Reading -> shelf.reading(today)
            New -> shelf.fresh
            Unread -> shelf.unread
            History -> shelf.history
        }
}
