package io.github.shuretokki.sonnet.library

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.MenuRow
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Offer what a person can do with one kept novel.
 *
 * @param novel Novel that a person held.
 * @param onClose Action that hides this sheet.
 * @param onEdit Action that stores a changed record.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordSheet(
    novel: NovelRecord,
    onClose: () -> Unit,
    onEdit: ((NovelRecord) -> NovelRecord) -> Unit
) = ModalBottomSheet(onClose) {
    fun edit(change: (NovelRecord) -> NovelRecord) {
        onEdit(change)
        onClose()
    }
    Text(
        novel.name,
        Modifier.padding(horizontal = Dimens.spaceMd),
        color = SonnetTheme.colors.text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.heading
    )
    val pin = if (novel.pinned) R.string.unpin else R.string.pin
    val save = if (novel.saved) R.string.unsave else R.string.save
    MenuRow(
        stringResource(pin),
        { edit { it.copy(pinned = !it.pinned) } }
    )
    MenuRow(
        stringResource(save),
        { edit { it.copy(saved = !it.saved) } }
    )
    if (novel.place != null) {
        MenuRow(
            stringResource(R.string.forget),
            { edit { it.copy(place = null, readDays = emptyList()) } }
        )
    }
    Spacer(Modifier.navigationBarsPadding())
}
