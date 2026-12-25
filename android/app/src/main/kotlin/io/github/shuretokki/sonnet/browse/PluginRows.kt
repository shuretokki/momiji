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
import androidx.compose.ui.graphics.SolidColor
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
import io.github.shuretokki.sonnet.browse.health.HealthNote
import io.github.shuretokki.sonnet.design.CompactButton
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
    val justInstalled: Set<SourceKey> = emptySet(),
    val adding: String? = null,
    val checking: HealthProgress? = null,
    val offline: Boolean = false
) {
    val busy get() = pendingOperations > 0
}

internal data class PluginList(
    val url: String,
    val count: Int? = null
) {
    private val path = url.substringAfter("://").split('/')
    private val onGitHub = path.size > 3 &&
        path[0] in setOf("raw.githubusercontent.com", "github.com")
    val name = if (onGitHub) path[2] else path[0]
    val owner = path[1].takeIf { onGitHub }
}

internal data class PluginsState(
    val lists: List<PluginList> = emptyList(),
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
    val low = SolidColor(c.outline.bottom)
    // only a first row fades. Later rows continue its lower tone.
    val edge = if (first) c.edge else low
    return clip(shape).background(c.card)
        .rowRim(shape, edge, low, first, last)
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
    low: Brush,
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
                    low,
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
        { HealthNote(p.health, p.lang) },
        p.iconUrl,
        modifier.clickable(role = Role.Button) { show = true }
    ) {
        if (row.hasUpdate && row.latest != null) {
            CompactButton(
                stringResource(R.string.update),
                { actions.update(row.latest) }
            )
        } else {
            Icon(
                painterResource(R.drawable.ph_caret_right),
                null,
                Modifier.padding(end = Dimens.spaceXs).size(18.dp),
                SonnetTheme.colors.textSoft
            )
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
    PluginIcon(title, iconUrl, Modifier.size(40.dp))
    Column(Modifier.weight(1f)) {
        Text(title, color = c.text, style = text.body)
        subtitle()
    }
    action()
}

@Composable
internal fun PluginIcon(
    name: String,
    url: String,
    modifier: Modifier = Modifier
) = Box(
    modifier.clip(SonnetTheme.shapes.medium)
        .background(SonnetTheme.colors.raised),
    Alignment.Center
) {
    var loaded by remember(url) { mutableStateOf(false) }
    if (!loaded) {
        Text(
            name.take(1),
            color = SonnetTheme.colors.textSoft,
            style = SonnetTheme.text.label
        )
    }
    AsyncImage(
        url,
        null,
        Modifier.fillMaxSize(),
        onSuccess = { loaded = true }
    )
}

@Composable
internal fun PluginLanguage(language: String) = Text(
    language,
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.note
)

internal fun String.siteName() =
    substringAfter("://").substringBefore('/').removePrefix("www.")
