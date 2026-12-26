package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import io.github.shuretokki.sonnet.shared.Dimens

/** Show one action of a sheet, with an icon before its name. */
@Composable
internal fun ActionRow(
    @DrawableRes icon: Int,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    tint: Color = SonnetTheme.colors.text
) = Row(
    modifier.fillMaxWidth().heightIn(min = RowSize.plain)
        .dimUnless(onClick != null)
        .pressRow(enabled = onClick != null, onClick = onClick ?: {})
        .padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    Icon(
        painterResource(icon),
        null,
        Modifier.size(IconSize.large),
        tint
    )
    Text(label, color = tint, style = SonnetTheme.text.name)
}
