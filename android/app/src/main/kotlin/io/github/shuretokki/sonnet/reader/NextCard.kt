package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.surface
import io.github.shuretokki.sonnet.reader.comic.comicEndSurface
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Pair a next chapter preview with other links at a chapter ending.
 *
 * @param next Next chapter's name and optional number.
 * @param onClick Opens a next chapter when a reader presses its row.
 * @param comic Whether to use a translucent comic surface.
 * @param links Additional navigation to show below this preview.
 */
@Composable
internal fun NextCard(
    next: ChapterName,
    onClick: () -> Unit,
    comic: Boolean,
    links: @Composable () -> Unit
) {
    val shape = SonnetTheme.shapes.large
    val fill = if (comic) {
        Modifier.surface(shape, comicEndSurface)
    } else {
        Modifier.surface(shape, SonnetTheme.colors.hero)
    }
    Column(Modifier.fillMaxWidth().then(fill)) {
        NextRow(next, onClick)
        Box(Modifier.padding(start = Dimens.spaceSm)) { links() }
    }
}
