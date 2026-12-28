package io.github.shuretokki.momiji.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.momiji.R

/**
 * Announce status changes without drawing visible text.
 *
 * @param text Message for a polite live region. Empty text gives no
 *     message.
 */
@Composable
internal fun SpokenStatus(text: String) = Box(
    Modifier.size(LineSize.thin).semantics {
        liveRegion = LiveRegionMode.Polite
        if (text.isNotEmpty()) this.text = AnnotatedString(text)
    }
)

/**
 * Describe search results for a screen reader in its current locale.
 *
 * @param count Number of matches, zero or more.
 * @return Localized message for zero matches or a pluralized count.
 */
@Composable
@ReadOnlyComposable
internal fun searchResultText(count: Int) = if (count == 0) {
    stringResource(R.string.search_misses)
} else {
    pluralStringResource(R.plurals.search_results, count, count)
}
