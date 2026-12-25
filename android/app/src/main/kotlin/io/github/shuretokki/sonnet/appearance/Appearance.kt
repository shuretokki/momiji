package io.github.shuretokki.sonnet.appearance

import kotlinx.serialization.Serializable

@Serializable
data class Appearance(
    val mode: Mode = Mode.System,
    val style: Style = Style.Crisp,
    val corners: Corners = Corners.Round,
    val scheme: Scheme = Scheme.Green,
    val navigation: NavigationStyle = NavigationStyle.Label,
    val black: Boolean = false,
    val font: Typeface? = null
) {
    /** Picked font, or a font that suits this style. */
    val typeface get() = font ?: when (style) {
        Style.Crisp -> Typeface.Inter
        Style.Soft -> Typeface.Outfit
    }
}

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
