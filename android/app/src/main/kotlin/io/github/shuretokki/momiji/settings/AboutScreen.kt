package io.github.shuretokki.momiji.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.SettingGroup
import io.github.shuretokki.momiji.design.SettingNote
import io.github.shuretokki.momiji.design.SettingRow
import io.github.shuretokki.momiji.design.SubPage

private const val PRINTS_URL =
    "https://www.clevelandart.org/open-access"
private const val REPOSITORY_FILES_URL =
    "https://github.com/shuretokki/momiji/blob/main"

/**
 * Show Momiji's installed version and links for credited works.
 *
 * @param version Version name from Android's installed package.
 * @param updates Manual update check for published builds.
 * @param onBack Action when a person taps Back.
 */
@Composable
internal fun AboutScreen(
    version: String,
    updates: @Composable () -> Unit,
    onBack: () -> Unit
) = SubPage(stringResource(R.string.about), onBack) {
    val browser = LocalUriHandler.current
    SettingGroup(null) {
        SettingRow(stringResource(R.string.version)) {
            SettingNote(version)
        }
        updates()
        LinkSetting(
            stringResource(R.string.about_app_license),
            {
                browser.openUri(
                    "$REPOSITORY_FILES_URL/LICENSES/Apache-2.0.txt"
                )
            }
        )
    }
    Credits()
}

@Composable
private fun Credits() {
    val browser = LocalUriHandler.current
    SettingGroup(stringResource(R.string.about_credits)) {
        LinkSetting(
            stringResource(
                R.string.comic_preview_credit,
                stringResource(R.string.comic_preview_title),
                stringResource(R.string.comic_preview_author)
            ),
            { browser.openUri("https://densho810.com/free/") }
        )
        LinkSetting(
            stringResource(R.string.about_prints_credit),
            { browser.openUri(PRINTS_URL) }
        )
        LinkSetting(
            stringResource(R.string.icons_credit),
            {
                browser.openUri(
                    "https://creativecommons.org/licenses/by/4.0/"
                )
            }
        )
        LinkSetting(
            stringResource(R.string.about_fonts_license),
            {
                browser.openUri(
                    "$REPOSITORY_FILES_URL/LICENSES/OFL-1.1.txt"
                )
            }
        )
        LinkSetting(
            stringResource(R.string.about_reuse),
            { browser.openUri("$REPOSITORY_FILES_URL/REUSE.toml") }
        )
    }
}
