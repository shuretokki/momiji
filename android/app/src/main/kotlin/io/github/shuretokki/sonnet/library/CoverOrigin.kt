package io.github.shuretokki.sonnet.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable

/**
 * Shelf that opened a novel last.
 *
 * Two shelves can show one novel. Only a pressed cover may grow into a
 * novel page and shrink back from there.
 */
@Stable
internal class CoverOrigin(private val held: MutableState<String?>) {
    /** Whether covers of this shelf may grow. */
    fun isFrom(shelf: String) = held.value == shelf

    fun set(shelf: String) {
        held.value = shelf
    }
}

@Composable
internal fun rememberCoverOrigin() = CoverOrigin(
    rememberSaveable { mutableStateOf(null) }
)
