package io.github.shuretokki.momiji.appearance

import kotlinx.serialization.Serializable

@Serializable
data class Appearance(
    val mode: Mode = Mode.System,
    val style: Style = Style.Crisp,
    val corners: Corners = Corners.Round,
    val scheme: Scheme = Scheme.Amber,
    val navigation: NavigationStyle = NavigationStyle.Label,
    val black: Boolean = false,
    val flat: Boolean = false,
    val font: Typeface? = null,
    val textPercent: Int = 100,
    val start: StartPage = StartPage.Home,
    val lessMotion: Boolean = false,
    val vibration: Boolean = true,
    val kindLabel: KindLabel = KindLabel.Above
) {
    /** Picked font, or a default. */
    val typeface get() = font ?: Typeface.Inter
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
    Amber,
    Grey
}

@Serializable
enum class NavigationStyle {
    Label,
    Dock,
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
