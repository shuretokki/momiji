package io.github.shuretokki.momiji.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Mark a comic cover without adding a separate screen reader label.
 *
 * @param modifier Position of this label on its cover.
 */
@Composable
internal fun ComicLabel(modifier: Modifier = Modifier) = Text(
    stringResource(R.string.kind_comic),
    modifier.clearAndSetSemantics { }
        .background(MomijiTheme.colors.raised, CircleShape)
        .padding(horizontal = Dimens.spaceXs),
    color = MomijiTheme.colors.text,
    style = MomijiTheme.text.label
)
