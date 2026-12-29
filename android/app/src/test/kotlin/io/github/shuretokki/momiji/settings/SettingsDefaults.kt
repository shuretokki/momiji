package io.github.shuretokki.momiji.settings

import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.AppearanceSerializer
import io.github.shuretokki.momiji.appearance.Typeface
import io.github.shuretokki.momiji.library.NovelShelfSerializer
import io.github.shuretokki.momiji.plugin.pluginSerializer
import io.github.shuretokki.momiji.reader.ReaderLayout
import io.github.shuretokki.momiji.reader.ReaderSettingsSerializer

private typealias ChoiceLabel = (String, Int) -> String

internal const val NAVIGATION_CHOICE_KEY = "navigation_styles"

internal fun settingsDefaults(
    choice: ChoiceLabel,
    text: (Int) -> String
) = mapOf(
    SettingsTopic.Reader to readerDefaults(choice, text),
    SettingsTopic.Comics to comicDefaults(choice),
    SettingsTopic.Appearance to appearanceDefaults(choice, text),
    null to mapOf(
        R.string.check_rate to choice(
            "check_rates",
            NovelShelfSerializer.defaultValue.checks.ordinal
        ),
        R.string.library_export to "—",
        R.string.library_import to "—",
        R.string.clear_pictures to "—",
        R.string.clear_history to "—"
    ),
    SettingsTopic.Plugins to mapOf(
        R.string.plugins_lists to pluginSerializer.defaultValue.lists
            .joinToString().ifEmpty { "Empty" },
        R.string.health_check_all to "—"
    )
)

private fun readerDefaults(choice: ChoiceLabel, text: (Int) -> String) =
    with(ReaderSettingsSerializer.defaultValue) {
        mapOf(
            R.string.font to font.title(text),
            R.string.text_size to "$textSizeSp sp",
            R.string.alignment to if (alignment == null) {
                val book = copy(layout = ReaderLayout.Book).edges
                val web = copy(layout = ReaderLayout.Web).edges
                val a = choice("reader_alignments", book.ordinal)
                val b = choice("reader_alignments", web.ordinal)
                "$a in Book, $b in Web novel"
            } else {
                choice("reader_alignments", edges.ordinal)
            },
            R.string.bold_word_starts to boldWordStarts.onOff(),
            R.string.line_spacing to "$lineSpacing em",
            R.string.paragraph_spacing to "$paragraphSpacing",
            R.string.letter_spacing to "$letterSpacing",
            R.string.margins to "$marginDp dp",
            R.string.background to choice(
                "reader_backgrounds",
                background.ordinal
            ),
            R.string.colour to "${custom.hueDeg}°",
            R.string.color_strength to "${custom.strengthPercent}%",
            R.string.brightness to "${custom.brightnessPercent}%",
            R.string.reading_layout to choice(
                "reader_layouts",
                layout.ordinal
            ),
            R.string.place_and_time to footer.onOff()
        ) + sharedReadingDefaults(choice)
    }

private fun comicDefaults(choice: ChoiceLabel) =
    with(ReaderSettingsSerializer.defaultValue.comic) {
        mapOf(
            R.string.comic_page_width to "$widthPercent%",
            R.string.comic_picture_gap to "$gapDp dp",
            R.string.comic_color to choice(
                "comic_colors",
                color.ordinal
            ),
            R.string.comic_dim to "$dimPercent%"
        ) + sharedReadingDefaults(choice)
    }

private fun sharedReadingDefaults(choice: ChoiceLabel) =
    with(ReaderSettingsSerializer.defaultValue) {
        mapOf(
            R.string.next_chapter to choice(
                "chapter_endings",
                ending.ordinal
            ),
            R.string.full_screen to fullScreen.onOff(),
            R.string.keep_screen_on to keepScreenOn.onOff(),
            R.string.volume_keys to volumeKeys.onOff()
        )
    }

private fun appearanceDefaults(
    choice: ChoiceLabel,
    text: (Int) -> String
) = with(AppearanceSerializer.defaultValue) {
    mapOf(
        R.string.appearance_mode to choice("modes", mode.ordinal),
        R.string.appearance_style to choice("styles", style.ordinal),
        R.string.appearance_corners to choice(
            "corners",
            corners.ordinal
        ),
        R.string.colour to choice("appearance_schemes", scheme.ordinal),
        R.string.flat_surfaces to flat.onOff(),
        R.string.black_background to black.onOff(),
        R.string.launcher_icon to text(LauncherIcon.Glass.label),
        R.string.font to typeface.title(text),
        R.string.text_size to "$textPercent%",
        R.string.appearance_navigation to choice(
            NAVIGATION_CHOICE_KEY,
            navigation.ordinal
        ),
        R.string.start_page to choice("start_pages", start.ordinal),
        R.string.home_top to choice("home_tops", homeTop.ordinal),
        R.string.kind_label to choice("kind_labels", kindLabel.ordinal),
        R.string.less_motion to lessMotion.onOff(),
        R.string.vibration to vibration.onOff()
    )
}

private fun Boolean.onOff() = if (this) "On" else "Off"

private fun Typeface.title(text: (Int) -> String) = label ?: text(
    if (this == Typeface.Serif) {
        R.string.font_system_serif
    } else {
        R.string.font_system
    }
)
