package io.github.shuretokki.momiji.source

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ComicLabel
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Put a Comic label over a cover without changing its dimensions.
 *
 * @param show Whether to show a label on this cover.
 * @param cover Content that draws this cover.
 */
@Composable
internal fun ComicCover(show: Boolean, cover: @Composable () -> Unit) =
    Box {
        cover()
        if (show) {
            ComicLabel(
                Modifier.align(Alignment.BottomStart).padding(
                    Dimens.spaceSm
                )
            )
        }
    }

/**
 * Append Comic to a title for screen readers.
 *
 * @param title Title as displayed on screen.
 * @param show Whether this title's cover shows a Comic label.
 * @return Modifier with speech text, or this modifier when hidden.
 */
@Composable
internal fun Modifier.comicTitleSemantics(
    title: String,
    show: Boolean
): Modifier {
    if (!show) return this
    val label = stringResource(R.string.kind_comic)
    val name = stringResource(R.string.kind_title, title, label)
    return clearAndSetSemantics { text = AnnotatedString(name) }
}
