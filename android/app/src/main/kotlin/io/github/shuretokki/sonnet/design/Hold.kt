package io.github.shuretokki.sonnet.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R

/**
 * Second action behind a long press.
 *
 * @property label Action name for a screen reader.
 * @property action Work to run after a long press.
 */
internal class Hold(val label: String, val action: () -> Unit)

/**
 * Name a long press that previews a novel outside its page.
 *
 * @param action Opens a preview of this novel.
 * @return Long-press action with a localized quick look label.
 */
@Composable
@ReadOnlyComposable
internal fun quickLook(action: () -> Unit) =
    Hold(stringResource(R.string.quick_look), action)

/**
 * Name a long press that offers what to do with a kept novel.
 *
 * @param action Shows available actions for this novel.
 * @return Long-press action with a localized options label.
 */
@Composable
@ReadOnlyComposable
internal fun options(action: () -> Unit) =
    Hold(stringResource(R.string.options), action)
