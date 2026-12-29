package io.github.shuretokki.momiji.design

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R

private val MARK_SIZE = 36.dp

/**
 * Place Momiji's decorative mark beside page controls.
 *
 * @param tint Mark color with contrast against cover or page color.
 */
@Composable
internal fun WelcomeMark(tint: Color) = Icon(
    painterResource(R.drawable.momiji_mark),
    null,
    Modifier.size(MARK_SIZE),
    tint
)
