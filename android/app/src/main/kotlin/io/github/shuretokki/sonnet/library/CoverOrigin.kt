package io.github.shuretokki.sonnet.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable

/**
 * Track which shelf opened a novel last.
 *
 * Two shelves can show one novel. Only a pressed cover may grow into a
 * novel page and shrink back from there.
 *
 * @param held Selected shelf key, or null until a shelf is selected.
 */
@Stable
internal class CoverOrigin(private val held: MutableState<String?>) {
    /**
     * Check whether this shelf may share covers with a novel page.
     *
     * @param shelf Stable key of a shelf or reading card.
     * @return True if that key was selected most recently.
     */
    fun isFrom(shelf: String) = held.value == shelf

    /**
     * Select a shelf before opening a novel from its cover.
     *
     * @param shelf Key also passed to [isFrom] when showing its covers.
     */
    fun set(shelf: String) {
        held.value = shelf
    }
}

/**
 * Keep a cover's shelf selection when a page restores its state.
 *
 * @return Tracker with no shelf selected until set or restored.
 */
@Composable
internal fun rememberCoverOrigin() = CoverOrigin(
    rememberSaveable { mutableStateOf(null) }
)
