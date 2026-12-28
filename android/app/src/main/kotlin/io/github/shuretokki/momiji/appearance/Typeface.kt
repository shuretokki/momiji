package io.github.shuretokki.momiji.appearance

import kotlinx.serialization.Serializable

/**
 * Font for this app's pages or for chapters.
 *
 * @property label Name of this font, or null for a phone's own font.
 * @property forInterface Whether this app's pages offer this font.
 */
@Serializable
enum class Typeface(val label: String?, val forInterface: Boolean) {
    System(null, true),
    Serif(null, false),
    Libron("Libron", false),
    Literata("Literata", false),
    Lora("Lora", false),
    Bitter("Bitter", false),
    Crimson("Crimson Pro", false),
    Garamond("EB Garamond", false),
    Inter("Inter", true),
    Outfit("Outfit", true),
    Figtree("Figtree", true),
    Geist("Geist", true),
    Jakarta("Plus Jakarta Sans", true),
    Nunito("Nunito", true),
    Lexend("Lexend", true),
    Atkinson("Atkinson Hyperlegible", true),
    OpenDyslexic("OpenDyslexic", true)
}
