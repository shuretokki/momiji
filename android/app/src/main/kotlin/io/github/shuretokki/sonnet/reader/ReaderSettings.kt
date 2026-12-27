package io.github.shuretokki.sonnet.reader

import android.content.Context
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.shuretokki.sonnet.appearance.Typeface
import io.github.shuretokki.sonnet.storage.JsonSerializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

internal val readerTextSizeSp = 14..30
internal val readerLineSpacing = 1.2f..2.4f
internal val readerMarginDp = 12..48
internal val readerParagraphSpacing = 0f..2f

// hundredths of a letter's height.
internal val readerLetterSpacing = 0..10

/**
 * How chapters look and behave.
 *
 * @property paragraphSpacing Gap after a paragraph, in text heights.
 * @property letterSpacing Extra room between letters, in hundredths of
 *   a letter's height.
 * @property knowsControls Whether a person saw how to show controls.
 */
@Serializable
internal data class ReaderSettings(
    val background: ReaderBackground = ReaderBackground.App,
    val font: Typeface = Typeface.Serif,
    val textSizeSp: Int = 19,
    val lineSpacing: Float = DEFAULT_LINE_SPACING,
    val marginDp: Int = 24,
    @SerialName("edges") val alignment: ReaderAlignment? = null,
    val fullScreen: Boolean = true,
    val boldWordStarts: Boolean = false,
    val layout: ReaderLayout = ReaderLayout.Book,
    val ending: ChapterEnding = ChapterEnding.Card,
    val paragraphSpacing: Float = 1f,
    val letterSpacing: Int = 0,
    val footer: Boolean = true,
    val keepScreenOn: Boolean = true,
    val volumeKeys: Boolean = false,
    val knowsControls: Boolean = false,
    val custom: CustomPage = CustomPage()
) {
    /** Text edges that a person picked, or what a layout suits. */
    val edges get() = alignment ?: when (layout) {
        ReaderLayout.Book -> ReaderAlignment.Justified
        ReaderLayout.Web -> ReaderAlignment.Start
    }

    fun clamped() = copy(
        textSizeSp = textSizeSp.coerceIn(readerTextSizeSp),
        lineSpacing = lineSpacing.takeUnless { it.isNaN() }
            ?.coerceIn(readerLineSpacing) ?: DEFAULT_LINE_SPACING,
        marginDp = marginDp.coerceIn(readerMarginDp),
        paragraphSpacing = paragraphSpacing.takeUnless { it.isNaN() }
            ?.coerceIn(readerParagraphSpacing) ?: 1f,
        letterSpacing = letterSpacing.coerceIn(readerLetterSpacing),
        custom = custom.clamped()
    )
}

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

private val Context.readerPreferences by dataStore(
    fileName = "reader.json",
    serializer = ReaderSettingsSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler {
        ReaderSettingsSerializer.defaultValue
    }
)

internal val Context.readerSettings get() = readerPreferences.data

internal suspend fun Context.updateReaderSettings(
    edit: (ReaderSettings) -> ReaderSettings
) {
    val _ = readerPreferences.updateData { edit(it).clamped() }
}
