package io.github.shuretokki.reader

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import io.github.shuretokki.reader.shared.DarkColors
import io.github.shuretokki.reader.shared.LightColors

private val Light =
    lightColorScheme(
        primary = LightColors.colorAction,
        background = LightColors.colorPage,
        onBackground = LightColors.colorText,
        surface = LightColors.colorCard,
        onSurface = LightColors.colorText,
        onSurfaceVariant = LightColors.colorTextSoft
    )

private val Dark =
    darkColorScheme(
        primary = DarkColors.colorAction,
        background = DarkColors.colorPage,
        onBackground = DarkColors.colorText,
        surface = DarkColors.colorCard,
        onSurface = DarkColors.colorText,
        onSurfaceVariant = DarkColors.colorTextSoft
    )

@Composable
fun ReaderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        content = content
    )
}
