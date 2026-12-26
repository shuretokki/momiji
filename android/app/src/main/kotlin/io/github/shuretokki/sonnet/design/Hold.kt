package io.github.shuretokki.sonnet.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R

/**
 * Second action behind a long press.
 *
 * @property label What a screen reader says for it.
 */
internal class Hold(val label: String, val action: () -> Unit)

/** Name a long press that shows a novel without opening it. */
@Composable
@ReadOnlyComposable
internal fun quickLook(action: () -> Unit) =
    Hold(stringResource(R.string.quick_look), action)

/** Name a long press that offers what to do with a kept novel. */
@Composable
@ReadOnlyComposable
internal fun options(action: () -> Unit) =
    Hold(stringResource(R.string.options), action)
