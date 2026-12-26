package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens

/** Name a page to open, with a note below its name. */
@Composable
internal fun LinkRow(
    @DrawableRes icon: Int,
    title: String,
    note: String,
    onClick: () -> Unit
) = Row(
    Modifier.fillMaxWidth().heightIn(min = RowSize.touch)
        .pressRow(onClick = onClick)
        .padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    Icon(
        painterResource(icon),
        null,
        Modifier.size(IconSize.medium),
        c.text
    )
    Column(Modifier.weight(1f)) {
        Text(title, color = c.text, style = SonnetTheme.text.name)
        Text(note, color = c.textSoft, style = SonnetTheme.text.note)
    }
    Icon(
        painterResource(R.drawable.ph_caret_right),
        null,
        Modifier.size(IconSize.small).mirrorInRtl(),
        c.textSoft
    )
}
