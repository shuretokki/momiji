package io.github.shuretokki.momiji.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ActionRow
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Offer what a person can do with one kept novel.
 *
 * Offer to forget reading only when this novel has a reading place.
 *
 * @param novel Novel that a person held.
 * @param onClose Action that hides this sheet.
 * @param onEdit Action that stores a changed record.
 */
@Composable
internal fun RecordSheet(
    novel: NovelRecord,
    onClose: () -> Unit,
    onEdit: ((NovelRecord) -> NovelRecord) -> Unit
) = MomijiSheet(onClose) { end ->
    Column(
        Modifier.padding(horizontal = Dimens.spaceMd)
            .padding(bottom = Dimens.spaceMd)
    ) {
        Text(
            novel.name,
            Modifier.padding(bottom = Dimens.spaceMd)
                .semantics { heading() },
            color = MomijiTheme.colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.heading
        )
        ActionRow(
            R.drawable.ph_push_pin_fill,
            stringResource(
                if (novel.pinned) R.string.unpin else R.string.pin
            ),
            { end { onEdit { it.copy(pinned = !it.pinned) } } },
            Modifier.cardRow(first = true, last = false)
        )
        KeepRows(novel) { edit -> end { onEdit(edit) } }
    }
}

@Composable
private fun ColumnScope.KeepRows(
    novel: NovelRecord,
    onEdit: ((NovelRecord) -> NovelRecord) -> Unit
) {
    val started = novel.place != null
    val (icon, label) = if (novel.saved) {
        R.drawable.ph_bookmark_simple_fill to R.string.unsave
    } else {
        R.drawable.ph_bookmark_simple to R.string.save
    }
    ActionRow(
        icon,
        stringResource(label),
        { onEdit { it.copy(saved = !it.saved) } },
        Modifier.cardRow(first = false, last = !started)
    )
    if (started) {
        ActionRow(
            R.drawable.ph_clock_counter_clockwise,
            stringResource(R.string.forget),
            { onEdit { it.forgotten() } },
            Modifier.cardRow(first = false, last = true),
            MomijiTheme.colors.error
        )
    }
}
