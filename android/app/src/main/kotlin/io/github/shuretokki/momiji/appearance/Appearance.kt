package io.github.shuretokki.momiji.appearance

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class Appearance(
    val mode: Mode = Mode.System,
    val style: Style = Style.Crisp,
    val corners: Corners = Corners.Round,
    val scheme: Scheme = Scheme.Brown,
    val navigation: NavigationStyle = NavigationStyle.Split,
    val black: Boolean = false,
    val flat: Boolean = true,
    val font: Typeface? = null,
    val textPercent: Int = 100,
    val start: StartPage = StartPage.Home,
    val lessMotion: Boolean = false,
    val vibration: Boolean = true,
    val kindLabel: KindLabel = KindLabel.Above,
    val homeTop: HomeTop = HomeTop.Cover,
    val coverQuality: CoverQuality = CoverQuality.Auto,
    val continueInNavigation: Boolean = navigation ==
        NavigationStyle.Split
) {
    /** Picked font, or a default. */
    val typeface get() = font ?: Typeface.Inter

    /** Font for a title's large name. A picked font replaces Libron. */
    val titleTypeface
        get() = typeface.takeIf { it != Typeface.Inter }
            ?: Typeface.Libron
}

internal val textPercents = 80..140

@Serializable
enum class Mode {
    System,
    Light,
    Dark
}

@Serializable
enum class Style {
    Crisp,
    Soft
}

@Serializable
enum class Corners {
    Round,
    Square
}

@Serializable
enum class Scheme {
    Wallpaper,
    Green,
    Blue,
    Purple,
    Red,
    Brown,
    Grey
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class NavigationStyle {
    Split,

    @JsonNames("Label", "Dock")
    Pages,
    Bar
}

/** Page that opens first. */
@Serializable
enum class StartPage {
    Home,
    Browse,
    Library
}

@Serializable
enum class KindLabel {
    Above,
    Beside,
    Word,
    Icon
}

@Serializable
enum class HomeTop { Cover, Card }

@Serializable
enum class CoverQuality { Auto, High, Original }
