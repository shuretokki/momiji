package io.github.shuretokki.momiji.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Group icon controls on one rounded background.
 *
 * @param content Controls to arrange side by side.
 */
@Composable
internal fun IconCapsule(content: @Composable RowScope.() -> Unit) =
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier.matchParentSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxWidth().height(PageSize.button)
                    .background(MomijiTheme.colors.card, CircleShape)
                    .outlined(CircleShape)
            )
        }
        Row(content = content)
    }
