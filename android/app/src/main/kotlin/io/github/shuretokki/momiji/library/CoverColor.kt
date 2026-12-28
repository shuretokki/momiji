package io.github.shuretokki.momiji.library

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.storage.JsonSerializer
import kotlinx.serialization.Serializable

private const val CHANNEL_MAX = 255
private const val LUMINANCE_LIMIT = 0.18f

/**
 * Keep an opaque ARGB sample tied to a cover on this phone.
 *
 * @property address Shelf cover address that identifies this sample.
 * @property argb Opaque sRGB color as a packed ARGB integer.
 */
@Serializable
internal data class SavedCoverColor(val address: String, val argb: Int)

@Serializable
internal data class CoverColorEntry(
    val key: NovelKey,
    val color: SavedCoverColor
)

@Serializable
internal data class CoverColors(
    val entries: List<CoverColorEntry> = emptyList()
)

/**
 * Open a store excluded from Android backup and device transfer.
 *
 * Call once per app process.
 *
 * @receiver Application context that owns this store.
 * @return Store that resets to empty if its file is corrupt.
 */
internal fun Context.coverColorStore() = DataStoreFactory.create(
    serializer = JsonSerializer(
        CoverColors(),
        CoverColors.serializer(),
        "cover colors"
    ),
    corruptionHandler = ReplaceFileCorruptionHandler { CoverColors() },
    produceFile = { noBackupFilesDir.resolve("cover-colors.json") }
)

/**
 * Average chromatic pixels and limit lightness for white text.
 *
 * @param pixels Packed sRGB pixels in ARGB order.
 * @return Opaque ARGB fill, or null when no visible pixels exist.
 */
internal fun coverColor(pixels: IntArray): Int? {
    val rgb = FloatArray(3)
    var gray = 0f
    var total = 0f
    var alpha = 0f
    for (px in pixels) {
        val a = (px ushr 24).toFloat()
        val r = px shr 16 and CHANNEL_MAX
        val g = px shr 8 and CHANNEL_MAX
        val b = px and CHANNEL_MAX
        val c = maxOf(r, g, b) - minOf(r, g, b)
        val w = a * c * c
        rgb[0] += r * w
        rgb[1] += g * w
        rgb[2] += b * w
        gray += r * a
        total += w
        alpha += a
    }
    if (alpha == 0f) return null
    val n = total * CHANNEL_MAX
    val g = gray / (alpha * CHANNEL_MAX)
    val fill = if (n > 0f) {
        Color(
            (rgb[0] / n).coerceAtMost(1f),
            (rgb[1] / n).coerceAtMost(1f),
            (rgb[2] / n).coerceAtMost(1f)
        )
    } else {
        Color(g, g, g)
    }
    val k = (LUMINANCE_LIMIT / fill.luminance()).coerceAtMost(1f)
    return Color(fill.red * k, fill.green * k, fill.blue * k).toArgb()
}

/**
 * Link a shelf cover to its source and any matching color sample.
 *
 * @receiver Saved or started title that supplies this cover.
 * @return Source picture, or null when no address is known.
 */
internal fun NovelRecord.coverPicture() = cover.picture(key.source)
    ?.copy(loadingColor = loadingColor)
