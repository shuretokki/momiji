package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens

private const val COVER_RATIO = 2f / 3f

@Composable
internal fun NovelTile(
    url: String?,
    title: String,
    onClick: () -> Unit,
    onQuickLook: () -> Unit
) = Column(
    Modifier.combinedClickable(
        role = Role.Button,
        onLongClickLabel = stringResource(R.string.quick_look),
        onLongClick = onQuickLook,
        onClick = onClick
    ).pressFeedback(),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    Cover(url, title, Modifier.fillMaxWidth())
    Text(
        title,
        color = SonnetTheme.colors.text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.note
    )
}

/**
 * Show a novel cover, with its title behind it until a picture loads.
 *
 * Screen readers skip it because each caller names its novel.
 *
 * @param url Picture address, or null when a source has none.
 * @param title Novel name.
 * @param modifier Must set a width.
 */
@Composable
fun Cover(url: String?, title: String, modifier: Modifier = Modifier) =
    Box(
        modifier.aspectRatio(COVER_RATIO)
            .clip(SonnetTheme.shapes.medium)
            .background(SonnetTheme.colors.raised)
            .clearAndSetSemantics { },
        Alignment.Center
    ) {
        Text(
            title,
            Modifier.padding(Dimens.spaceSm),
            color = SonnetTheme.colors.textSoft,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.label
        )
        AsyncImage(
            url,
            contentDescription = null,
            Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
