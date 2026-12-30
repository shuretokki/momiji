package io.github.shuretokki.momiji.settings

import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Corners
import io.github.shuretokki.momiji.appearance.HomeTop
import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.appearance.Mode
import io.github.shuretokki.momiji.appearance.NavigationStyle
import io.github.shuretokki.momiji.appearance.Scheme
import io.github.shuretokki.momiji.appearance.StartPage
import io.github.shuretokki.momiji.appearance.Style
import io.github.shuretokki.momiji.appearance.Typeface
import io.github.shuretokki.momiji.appearance.textPercents
import io.github.shuretokki.momiji.reader.ChapterEnding
import io.github.shuretokki.momiji.reader.CustomPage
import io.github.shuretokki.momiji.reader.ReaderAlignment
import io.github.shuretokki.momiji.reader.ReaderBackground
import io.github.shuretokki.momiji.reader.ReaderLayout
import io.github.shuretokki.momiji.reader.ReaderSettings
import io.github.shuretokki.momiji.reader.comic.ComicColor
import io.github.shuretokki.momiji.reader.comic.ComicSettings
import io.github.shuretokki.momiji.reader.comic.comicDimPercent
import io.github.shuretokki.momiji.reader.comic.comicGapDp
import io.github.shuretokki.momiji.reader.comic.comicWidthPercent
import io.github.shuretokki.momiji.reader.customHueDeg
import io.github.shuretokki.momiji.reader.customPercent
import io.github.shuretokki.momiji.reader.readerLetterSpacing
import io.github.shuretokki.momiji.reader.readerLineSpacing
import io.github.shuretokki.momiji.reader.readerMarginDp
import io.github.shuretokki.momiji.reader.readerParagraphSpacing
import io.github.shuretokki.momiji.reader.readerTextSizeSp
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.numericFloat
import io.kotest.property.arbitrary.orNull

/** Any appearance that this app's settings pages can save. */
internal val appearances = arbitrary {
    Appearance(
        mode = Arb.enum<Mode>().bind(),
        style = Arb.enum<Style>().bind(),
        corners = Arb.enum<Corners>().bind(),
        scheme = Arb.enum<Scheme>().bind(),
        navigation = Arb.enum<NavigationStyle>().bind(),
        black = Arb.boolean().bind(),
        flat = Arb.boolean().bind(),
        font = Arb.enum<Typeface>().orNull().bind(),
        textPercent = Arb.int(textPercents).bind(),
        start = Arb.enum<StartPage>().bind(),
        lessMotion = Arb.boolean().bind(),
        vibration = Arb.boolean().bind(),
        kindLabel = Arb.enum<KindLabel>().bind(),
        homeTop = Arb.enum<HomeTop>().bind(),
        continueInNavigation = Arb.boolean().bind()
    )
}

private val comics = arbitrary {
    ComicSettings(
        widthPercent = Arb.int(comicWidthPercent).bind(),
        gapDp = Arb.int(comicGapDp).bind(),
        color = Arb.enum<ComicColor>().bind(),
        dimPercent = Arb.int(comicDimPercent).bind()
    )
}

private val customPages = arbitrary {
    CustomPage(
        hueDeg = Arb.int(customHueDeg).bind(),
        strengthPercent = Arb.int(customPercent).bind(),
        brightnessPercent = Arb.int(customPercent).bind()
    )
}

private fun floats(range: ClosedFloatingPointRange<Float>) =
    Arb.numericFloat(range.start, range.endInclusive)

/** Any reader settings within their supported ranges. */
internal val readers = arbitrary {
    ReaderSettings(
        background = Arb.enum<ReaderBackground>().bind(),
        font = Arb.enum<Typeface>().bind(),
        textSizeSp = Arb.int(readerTextSizeSp).bind(),
        lineSpacing = floats(readerLineSpacing).bind(),
        marginDp = Arb.int(readerMarginDp).bind(),
        alignment = Arb.enum<ReaderAlignment>().orNull().bind(),
        fullScreen = Arb.boolean().bind(),
        boldWordStarts = Arb.boolean().bind(),
        layout = Arb.enum<ReaderLayout>().bind(),
        ending = Arb.enum<ChapterEnding>().bind(),
        paragraphSpacing = floats(readerParagraphSpacing).bind(),
        letterSpacing = Arb.int(readerLetterSpacing).bind(),
        footer = Arb.boolean().bind(),
        keepScreenOn = Arb.boolean().bind(),
        volumeKeys = Arb.boolean().bind(),
        knowsControls = Arb.boolean().bind(),
        custom = customPages.bind(),
        comic = comics.bind()
    )
}
