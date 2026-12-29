package io.github.shuretokki.momiji.reader

import android.content.Context
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.shuretokki.momiji.appearance.Typeface
import io.github.shuretokki.momiji.reader.comic.ComicSettings
import io.github.shuretokki.momiji.storage.JsonSerializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Configure chapter appearance, navigation, and display behavior.
 */
@Serializable
internal data class ReaderSettings(
    val background: ReaderBackground = ReaderBackground.App,
    val font: Typeface = Typeface.Libron,
    val textSizeSp: Int = 19,
    val lineSpacing: Float = DEFAULT_LINE_SPACING,
    val marginDp: Int = 24,
    @SerialName("edges") val alignment: ReaderAlignment? = null,
    val fullScreen: Boolean = true,
    val boldWordStarts: Boolean = false,
    val layout: ReaderLayout = ReaderLayout.Web,
    val ending: ChapterEnding = ChapterEnding.Pull,
    /** Set a gap after each paragraph in text heights. */
    val paragraphSpacing: Float = 1f,
    /** Add space between letters in hundredths of an em. */
    val letterSpacing: Int = 0,
    val footer: Boolean = true,
    val keepScreenOn: Boolean = true,
    val volumeKeys: Boolean = false,
    /** Record whether a person saw how to show controls. */
    val knowsControls: Boolean = false,
    val custom: CustomPage = CustomPage(),
    val comic: ComicSettings = ComicSettings()
) {
    /** Text edges that a person picked, or what a layout suits. */
    val edges get() = alignment ?: when (layout) {
        ReaderLayout.Book -> ReaderAlignment.Justified
        ReaderLayout.Web -> ReaderAlignment.Start
    }

    /**
     * Bring numeric preferences within supported reading ranges.
     *
     * @return Bounded settings with defaults for NaN spacing.
     */
    fun clamped() = copy(
        textSizeSp = textSizeSp.coerceIn(readerTextSizeSp),
        lineSpacing = lineSpacing.takeUnless { it.isNaN() }
            ?.coerceIn(readerLineSpacing) ?: DEFAULT_LINE_SPACING,
        marginDp = marginDp.coerceIn(readerMarginDp),
        paragraphSpacing = paragraphSpacing.takeUnless { it.isNaN() }
            ?.coerceIn(readerParagraphSpacing) ?: 1f,
        letterSpacing = letterSpacing.coerceIn(readerLetterSpacing),
        custom = custom.clamped(),
        comic = comic.clamped()
    )
}

internal val readerTextSizeSp = 14..30
internal val readerLineSpacing = 1.2f..2.4f
internal val readerMarginDp = 12..48
internal val readerParagraphSpacing = 0f..2f

// hundredths of a letter's height.
internal val readerLetterSpacing = 0..10

private const val DEFAULT_LINE_SPACING = 1.6f

@Serializable
internal enum class ReaderAlignment { Start, Justified }

/** How paragraphs and a chapter title look. */
@Serializable
internal enum class ReaderLayout { Book, Web }

/** How a next chapter opens at an end. */
@Serializable
internal enum class ChapterEnding { Card, Scroll, Pull }

internal object ReaderSettingsSerializer : Serializer<ReaderSettings> {
    private val json = JsonSerializer(
        ReaderSettings(),
        ReaderSettings.serializer(),
        "reader settings"
    )
    override val defaultValue = json.defaultValue

    override suspend fun readFrom(input: InputStream) =
        json.readFrom(input).clamped()

    override suspend fun writeTo(
        t: ReaderSettings,
        output: OutputStream
    ) = json.writeTo(t, output)
}

internal val Context.readerSettings get() = readerPreferences.data

/**
 * Save a change to reader preferences with supported numeric values.
 *
 * @param edit Transformation from stored to desired settings.
 */
internal suspend fun Context.updateReaderSettings(
    edit: (ReaderSettings) -> ReaderSettings
) {
    val _ = readerPreferences.updateData { edit(it).clamped() }
}

private val Context.readerPreferences by dataStore(
    fileName = "reader.json",
    serializer = ReaderSettingsSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler {
        ReaderSettingsSerializer.defaultValue
    }
)
