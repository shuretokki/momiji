package io.github.shuretokki.momiji.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show a menu action or put a check beside an active choice.
 *
 * @param label Text of this line.
 * @param onClick Action that this line starts.
 * @param selected Whether this choice is active. Null marks an action.
 * @param note Trailing text, or null to leave out this text.
 * @param family Font for this label, or null to use its text style.
 */
@Composable
internal fun MenuRow(
    label: String,
    onClick: () -> Unit,
    selected: Boolean? = null,
    note: String? = null,
    family: FontFamily? = null
) = Row(
    Modifier.fillMaxWidth().heightIn(min = RowSize.touch)
        .menuChoice(selected, onClick)
        .padding(horizontal = Dimens.spaceMd),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    val c = MomijiTheme.colors
    val active = selected == true
    Box(Modifier.size(IconSize.medium)) {
        if (active) {
            Icon(
                painterResource(R.drawable.solar_check),
                null,
                tint = c.action
            )
        }
    }
    Text(
        label,
        Modifier.weight(1f),
        color = if (active) c.action else c.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fontFamily = family,
        style = MomijiTheme.text.name
    )
    note?.let {
        Text(it, color = c.textSoft, style = MomijiTheme.text.note)
    }
}

private fun Modifier.menuChoice(
    selected: Boolean?,
    onClick: () -> Unit
) = if (selected == null) {
    clickable(role = Role.Button, onClick = onClick)
} else {
    selectable(selected, role = Role.RadioButton, onClick = onClick)
}
