package io.github.shuretokki.sonnet.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R

/**
 * Show a button.
 *
 * @param onClick Action, or null while a button waits and stays dim.
 * @param look Accent for one main action on a page, Quiet for others,
 *   Light on a green card, Danger for what cannot come back, Plain
 *   for text without a shape in its surrounding color.
 */
@Composable
internal fun SonnetButton(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    look: ButtonLook = ButtonLook.Accent,
    size: ButtonSize = ButtonSize.Regular,
    content: @Composable RowScope.() -> Unit
) = ButtonBody(
    onClick,
    look,
    size,
    modifier.dimUnless(onClick != null),
    content
)

/** Show a button that holds only text. */
@Composable
internal fun SonnetButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = ButtonLook.Accent,
    size: ButtonSize = ButtonSize.Regular
) = SonnetButton(onClick, modifier, look, size) { Text(label) }

/**
 * Size of a button. Both take touches on 48 dp.
 *
 * @property inset Space above and below that still takes touches.
 */
internal enum class ButtonSize(
    val height: Dp,
    val side: Dp,
    val inset: Dp
) {
    Compact(RowSize.chip, 16.dp, RowSize.chipInset),
    Regular(RowSize.touch, 20.dp, 0.dp),
    Large(60.dp, 14.dp, 0.dp)
}

/** Colors of a button. */
internal enum class ButtonLook { Accent, Quiet, Light, Danger, Plain }

@Composable
private fun ButtonBody(
    onClick: (() -> Unit)?,
    look: ButtonLook,
    size: ButtonSize,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val large = size == ButtonSize.Large
    val shapes = SonnetTheme.shapes
    val shape = if (large) shapes.large else shapes.small
    val text = SonnetTheme.text
    val style =
        if (size == ButtonSize.Compact) text.label else text.setting
    val ready = onClick != null
    Row(
        modifier.pressWhen(ready).pressArea(
            shape,
            PaddingValues(vertical = size.inset),
            ready,
            onClick ?: {}
        ).fill(look, shape).heightIn(min = size.height)
            .padding(horizontal = size.side),
        Arrangement.Center,
        Alignment.CenterVertically
    ) {
        CompositionLocalProvider(
            LocalContentColor provides look.contentColor(),
            LocalTextStyle provides
                style.copy(fontWeight = FontWeight.SemiBold)
        ) { content() }
    }
}

/**
 * Show a button that keeps its width while its work runs.
 *
 * @param busy Whether that work runs now. Presses then do nothing.
 */
@Composable
internal fun BusyButton(
    label: String,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = ButtonLook.Accent
) {
    val text = stringResource(R.string.button_working)
    val mod = modifier.semantics {
        if (busy) stateDescription = text
    }
    ButtonBody(
        onClick.takeUnless { busy },
        look,
        ButtonSize.Regular,
        mod
    ) { BusyLabel(label, busy) }
}

@Composable
private fun BusyLabel(label: String, busy: Boolean) =
    Box(contentAlignment = Alignment.Center) {
        val color = LocalContentColor.current
        Text(label, color = if (busy) Color.Transparent else color)
        if (busy) {
            Spinner(Modifier.clearAndSetSemantics { }, color = color)
        }
    }

@Composable
@ReadOnlyComposable
private fun Modifier.fill(look: ButtonLook, shape: Shape): Modifier {
    val c = SonnetTheme.colors
    val brush = when (look) {
        ButtonLook.Accent -> c.hero
        ButtonLook.Quiet -> SolidColor(c.raised)
        ButtonLook.Light -> SolidColor(Color.White)
        ButtonLook.Danger -> SolidColor(DANGER)
        ButtonLook.Plain -> null
    }
    return when {
        brush == null -> this

        look == ButtonLook.Light -> background(brush, shape)

        else -> background(brush, shape).border(
            LineSize.thin,
            c.edge,
            shape
        )
    }
}

private val DANGER = Color(color = 0xFFA5332C)

@Composable
@ReadOnlyComposable
private fun ButtonLook.contentColor() = when (this) {
    ButtonLook.Accent, ButtonLook.Danger ->
        SonnetTheme.colors.onHero

    ButtonLook.Quiet -> SonnetTheme.colors.text

    ButtonLook.Light -> Color.Black

    ButtonLook.Plain -> LocalContentColor.current
}

@Composable
internal fun Modifier.dimUnless(ready: Boolean): Modifier {
    val alpha by animateFloatAsState(
        if (ready) 1f else Fade.OFF,
        pageFadeSpring
    )
    return graphicsLayer { this.alpha = alpha }
}

@Composable
internal fun Modifier.pressWhen(enabled: Boolean): Modifier =
    if (enabled) pressFeedback() else this
