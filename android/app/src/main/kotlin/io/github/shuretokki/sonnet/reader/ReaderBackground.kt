package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.graphics.Color
import io.github.shuretokki.sonnet.design.SonnetColors
import io.github.shuretokki.sonnet.design.onPage
import kotlinx.serialization.Serializable

/** Page color with a text color that reads well on it. */
internal data class ReaderPalette(val page: Color, val text: Color)

/** Page behind a chapter, dark ones before light ones. */
@Serializable
internal enum class ReaderBackground(
    private val own: ReaderPalette? = null
) {
    App,

    Black(
        Color(color = 0xFF000000),
        Color(color = 0xFFCCCCCC)
    ),

    Grey(
        Color(color = 0xFF222426),
        Color(color = 0xFFD8DADC)
    ),

    Brown(
        Color(color = 0xFF231C17),
        Color(color = 0xFFDDD0C1)
    ),

    Green(
        Color(color = 0xFF14201A),
        Color(color = 0xFFCBD8CD)
    ),

    Blue(
        Color(color = 0xFF101824),
        Color(color = 0xFFC9D3E0)
    ),

    White(
        Color(color = 0xFFFFFFFF),
        Color(color = 0xFF202122)
    ),

    Paper(
        Color(color = 0xFFF5EEE1),
        Color(color = 0xFF302A23)
    ),

    Sepia(
        Color(color = 0xFFEAD9B8),
        Color(color = 0xFF43331F)
    ),

    Mint(
        Color(color = 0xFFDCE9DA),
        Color(color = 0xFF233026)
    ),

    Sky(
        Color(color = 0xFFDDE7F0),
        Color(color = 0xFF1F2A35)
    ),

    Rose(
        Color(color = 0xFFF4E2E1),
        Color(color = 0xFF3A2727)
    );

    constructor(page: Color, text: Color) :
        this(ReaderPalette(page, text))

    fun palette(app: SonnetColors) =
        own ?: ReaderPalette(app.page, app.text)

    fun colors(app: SonnetColors) =
        own?.let { app.onPage(it.page, it.text) } ?: app
}
