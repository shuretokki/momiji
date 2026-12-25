package io.github.shuretokki.sonnet.browse

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.health.HealthLabel
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.shared.Dimens

internal enum class PluginNotice(@StringRes val text: Int) {
    Unreachable(R.string.plugins_unreachable),
    InvalidList(R.string.plugins_invalid_list),
    CodeChanged(R.string.plugins_code_changed)
}

internal data class PluginRow(
    val plugin: InstalledPlugin,
    val latest: PluginEntry?,
    val status: PluginStatus = PluginStatus()
) {
    val hasUpdate get() = latest != null &&
        latest.plugin.version != plugin.current.version
}

internal data class PluginSearch(
    val term: String = "",
    val language: String? = null,
    val usePhoneLanguage: Boolean = true
)

internal data class PluginStatus(
    val pendingOperations: Int = 0,
    val notice: PluginNotice? = null,
    val installing: Set<SourceKey> = emptySet(),
    val checking: HealthProgress? = null,
    val offline: Boolean = false
) {
    val busy get() = pendingOperations > 0
}

internal data class PluginsState(
    val lists: List<String> = emptyList(),
    val installed: List<PluginRow> = emptyList(),
    val available: List<PluginEntry> = emptyList(),
    val languageCounts: Map<String, Int> = emptyMap(),
    val selectedLanguage: String? = null,
    val search: PluginSearch = PluginSearch(),
    val status: PluginStatus = PluginStatus()
)

@Composable
@ReadOnlyComposable
internal fun Modifier.pluginCardRow(
    first: Boolean,
    last: Boolean
): Modifier {
    val shape = SonnetTheme.shapes.large.rowShape(first, last)
    val c = SonnetTheme.colors
    return clip(shape).background(c.card)
        .rowRim(shape, c.edge, first, last)
}

private fun CornerBasedShape.rowShape(
    first: Boolean,
    last: Boolean
): CornerBasedShape {
    val zero = CornerSize(0.dp)
    return copy(
        topStart = if (first) topStart else zero,
        topEnd = if (first) topEnd else zero,
        bottomStart = if (last) bottomStart else zero,
        bottomEnd = if (last) bottomEnd else zero
    )
}

private fun Modifier.rowRim(
    shape: CornerBasedShape,
    edge: Brush,
    first: Boolean,
    last: Boolean
): Modifier = drawWithCache {
    val w = 1.dp.roundToPx().toFloat()
    val inset = w / 2
    val top = if (first) inset else -w
    val end = if (last) size.height - inset else size.height + w
    val rim = shape.createOutline(
        Size(size.width - w, end - top),
        layoutDirection,
        this
    )
    onDrawWithContent {
        drawContent()
        clipRect {
            translate(left = inset, top = top) {
                drawOutline(rim, edge, style = Stroke(w))
            }
            if (!last) {
                drawRect(
                    edge,
                    topLeft = Offset(w, size.height - w),
                    size = Size(size.width - w - w, w)
                )
            }
        }
    }
}

@Composable
internal fun InstalledPluginRow(
    row: PluginRow,
    actions: PluginActions,
    modifier: Modifier = Modifier
) {
    val p = row.plugin
    var show by remember { mutableStateOf(false) }
    PluginLine(
        p.name,
        {
            HealthLabel(p.health)
            PluginLanguage(p.lang)
        },
        p.iconUrl,
        modifier.clickable(role = Role.Button) { show = true }
    ) {
        if (row.hasUpdate && row.latest != null) {
            Button({ actions.update(row.latest) }) {
                Text(stringResource(R.string.update))
            }
        } else {
            Icon(painterResource(R.drawable.ph_caret_right), null)
        }
    }
    if (show) PluginDetailsSheet(row, actions) { show = false }
}

@Composable
internal fun PluginLine(
    title: String,
    subtitle: @Composable () -> Unit,
    iconUrl: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp)
        .padding(Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    val text = SonnetTheme.text
    Box(
        Modifier.size(40.dp).clip(SonnetTheme.shapes.medium)
            .background(c.raised),
        Alignment.Center
    ) {
        var loaded by remember(iconUrl) { mutableStateOf(false) }
        if (!loaded) {
            Text(title.take(1), color = c.textSoft, style = text.label)
        }
        AsyncImage(
            iconUrl,
            null,
            Modifier.fillMaxSize(),
            onSuccess = { loaded = true }
        )
    }
    Column(Modifier.weight(1f)) {
        Text(title, color = c.text, style = text.body)
        subtitle()
    }
    action()
}

@Composable
internal fun PluginLanguage(language: String) = Text(
    language,
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.note
)
