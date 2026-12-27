package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens

internal val SETTING_HEIGHT = RowSize.touch
private val LABEL_CARD_GAP = 10.dp
private val LINE_AFTER_ICON =
    Dimens.spaceMd + IconSize.medium + Dimens.spaceTile
private const val SWITCH_SCALE = 0.8f

/** Hold related settings under a small name. */
@Composable
internal fun SettingGroup(
    title: String?,
    modifier: Modifier = Modifier,
    afterTitle: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) = Column(modifier) {
    if (title != null) {
        Text(
            title,
            Modifier.padding(
                start = Dimens.spaceXs,
                top = if (afterTitle) 0.dp else PageSize.section,
                bottom = LABEL_CARD_GAP
            )
                .semantics { heading() },
            color = SonnetTheme.colors.textSoft,
            style = SonnetTheme.text.label
        )
    }
    val shape = SonnetTheme.shapes.large
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(SonnetTheme.colors.card).outlined(shape)
    ) {
        // each row draws a line on top. this clips a first one away.
        Column(Modifier.offset(y = (-1).dp), content = content)
    }
}

/**
 * Show a setting name with its control beside or below it.
 *
 * @param label Name of this setting.
 * @param icon Picture before that name, or null.
 * @param line Whether a divider above separates it from others.
 * @param content Control that ends this row.
 */
@Composable
internal fun SettingRow(
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    line: Boolean = true,
    content: @Composable RowScope.() -> Unit = {}
) = SettingRowContent(
    label,
    modifier.lineOnTop(line, afterIcon = icon != null),
    icon,
    content
)

@Composable
internal fun SettingRow(
    label: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    content: @Composable RowScope.() -> Unit = {}
) = SettingRow(label, Modifier.pressRow(onClick = onClick), icon) {
    content()
}

@Composable
private fun SettingRowContent(
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    content: @Composable RowScope.() -> Unit
) {
    val c = SonnetTheme.colors
    val gap = Dimens.spaceTile
    FlowRow(
        modifier.fillMaxWidth().heightIn(min = SETTING_HEIGHT)
            .padding(horizontal = Dimens.spaceMd),
        Arrangement.spacedBy(gap, Alignment.End),
        Arrangement.Center,
        Alignment.CenterVertically
    ) {
        icon?.let {
            Icon(
                painterResource(it),
                null,
                Modifier.size(IconSize.medium),
                c.text
            )
        }
        Text(
            label,
            Modifier.weight(1f).padding(vertical = Dimens.spaceXs),
            color = c.text,
            style = SonnetTheme.text.setting
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
@ReadOnlyComposable
private fun Modifier.lineOnTop(
    shown: Boolean,
    afterIcon: Boolean
): Modifier {
    if (!shown) return this
    val line = SonnetTheme.colors.text.copy(alpha = Fade.FAINT)
    return drawBehind {
        val inset =
            (if (afterIcon) LINE_AFTER_ICON else Dimens.spaceMd).toPx()
        val ltr = layoutDirection == LayoutDirection.Ltr
        drawLine(
            line,
            Offset(if (ltr) inset else 0f, 0f),
            Offset(if (ltr) size.width else size.width - inset, 0f),
            LineSize.thin.toPx()
        )
    }
}

/** Show what a setting holds now. */
@Composable
internal fun SettingNote(text: String) = Text(
    text,
    color = SonnetTheme.colors.textSoft,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    style = SonnetTheme.text.note
)

/** Open another page from a list of settings. */
@Composable
internal fun LinkSetting(
    label: String,
    onClick: (() -> Unit)?,
    @DrawableRes icon: Int? = null,
    note: String? = null
) = SettingRowContent(
    label,
    Modifier.clickable(
        enabled = onClick != null,
        role = Role.Button,
        onClick = onClick ?: {}
    ).lineOnTop(true, afterIcon = icon != null)
        .dimUnless(onClick != null),
    icon
) {
    note?.let { SettingNote(it) }
    Icon(
        painterResource(R.drawable.ph_caret_right),
        null,
        Modifier.size(IconSize.small).mirrorInRtl(),
        SonnetTheme.colors.textSoft
    )
}

@Composable
internal fun SwitchSetting(
    label: String,
    checked: Boolean,
    onChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    line: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val mod = modifier.toggleable(
        checked,
        enabled = onChange != null,
        role = Role.Switch
    ) { on ->
        if (onChange == null) return@toggleable
        haptic.performHapticFeedback(
            if (on) {
                HapticFeedbackType.ToggleOn
            } else {
                HapticFeedbackType.ToggleOff
            }
        )
        onChange(on)
    }
    SettingRowContent(
        label,
        mod.lineOnTop(line, afterIcon = false)
            .dimUnless(onChange != null)
    ) {
        Switch(checked, null, Modifier.scale(SWITCH_SCALE))
    }
}

/**
 * Show a setting whose choices open in a menu.
 *
 * @param picked Choice in use.
 * @param content Menu rows. They receive a close function.
 */
@Composable
internal fun MenuSetting(
    label: String,
    picked: String,
    @DrawableRes icon: Int? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) = AnchoredMenu({ open ->
    SettingRow(
        label,
        Modifier.clickable(role = Role.DropdownList, onClick = open),
        icon
    ) {
        SettingNote(picked)
        Icon(
            painterResource(R.drawable.ph_caret_up_down),
            null,
            Modifier.size(IconSize.small),
            SonnetTheme.colors.textSoft
        )
    }
}, content = content)
