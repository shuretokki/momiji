package io.github.shuretokki.momiji.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.momiji.BuildConfig
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.Typeface
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.SettingGroup
import io.github.shuretokki.momiji.design.SubPage
import io.github.shuretokki.momiji.design.WelcomeMark
import io.github.shuretokki.momiji.design.rememberFontFamily
import io.github.shuretokki.momiji.shared.Dimens

private const val REPOSITORY = "https://github.com/shuretokki/momiji"
private const val FILES = "$REPOSITORY/blob/main"
private const val PRINTS_URL =
    "https://www.clevelandart.org/open-access"

/**
 * Show Momiji’s edition, project links and app information.
 *
 * @param updates Installed version and manual check for updates.
 * @param onLink Open a project or license page in a browser.
 * @param onBack Return to Settings.
 */
@Composable
internal fun AboutScreen(
    updates: @Composable () -> Unit,
    onLink: (String) -> Unit,
    onBack: () -> Unit
) = SubPage(stringResource(R.string.about), onBack) {
    var open by rememberSaveable { mutableStateOf<InfoPage?>(null) }
    AppHeading()
    SettingGroup(stringResource(R.string.about_project)) {
        updates()
        LinkSetting(
            stringResource(R.string.about_github),
            { onLink(REPOSITORY) },
            R.drawable.solar_code
        )
        LinkSetting(
            stringResource(R.string.about_report),
            { onLink("$REPOSITORY/issues/new/choose") },
            R.drawable.solar_danger_circle
        )
    }
    SettingGroup(
        stringResource(R.string.about_information),
        Modifier.padding(top = Dimens.spaceXs)
    ) {
        for (page in InfoPage.entries) {
            LinkSetting(
                stringResource(page.label),
                { open = page },
                page.icon
            )
        }
    }
    Text(
        stringResource(R.string.about_author),
        Modifier.align(Alignment.CenterHorizontally)
            .padding(top = Dimens.spaceLg),
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.label
    )
    open?.let { InfoSheet(it, onLink) { open = null } }
}

@Composable
private fun AppHeading() = Row(
    Modifier.fillMaxWidth().padding(vertical = Dimens.spaceSm),
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceTile),
    verticalAlignment = Alignment.CenterVertically
) {
    val colors = MomijiTheme.colors
    WelcomeMark(colors.action)
    Text(
        stringResource(R.string.app_name),
        Modifier.weight(1f),
        color = colors.text,
        fontFamily = rememberFontFamily(Typeface.Libron),
        style = MomijiTheme.text.title
    )
    val edition = when (BuildConfig.BUILD_TYPE) {
        "release" -> stringResource(R.string.about_standard)

        "offline" -> stringResource(R.string.about_offline)

        else -> BuildConfig.BUILD_TYPE.replaceFirstChar {
            it.titlecase()
        }
    }
    Text(
        edition,
        color = colors.textSoft,
        style = MomijiTheme.text.setting
    )
}

private enum class InfoPage(val label: Int, val icon: Int) {
    Credits(R.string.about_credits, R.drawable.solar_gallery_wide),
    Licenses(R.string.about_licenses, R.drawable.solar_clipboard_text),
    Privacy(
        R.string.about_privacy,
        R.drawable.solar_lock_keyhole_minimalistic
    )
}

@Composable
private fun InfoSheet(
    page: InfoPage,
    onLink: (String) -> Unit,
    close: () -> Unit
) = MomijiSheet(close) { end ->
    Column(
        Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceMd),
        Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(page.label),
            Modifier.semantics { heading() },
            style = MomijiTheme.text.heading
        )
        when (page) {
            InfoPage.Credits -> Credits(onLink)
            InfoPage.Licenses -> Licenses(onLink)
            InfoPage.Privacy -> Privacy()
        }
        MomijiButton(
            stringResource(R.string.verify_done),
            { end {} }
        )
    }
}

@Composable
private fun Credits(onLink: (String) -> Unit) {
    SettingGroup(null) {
        LinkSetting(
            stringResource(
                R.string.comic_preview_credit,
                stringResource(R.string.comic_preview_title),
                stringResource(R.string.comic_preview_author)
            ),
            { onLink("https://densho810.com/free/") }
        )
        LinkSetting(
            stringResource(R.string.about_prints_credit),
            { onLink(PRINTS_URL) }
        )
        LinkSetting(
            stringResource(R.string.icons_credit),
            {
                onLink(
                    "https://creativecommons.org/licenses/by/4.0/"
                )
            }
        )
    }
}

@Composable
private fun Licenses(onLink: (String) -> Unit) {
    SettingGroup(null) {
        LinkSetting(
            stringResource(R.string.about_app_license),
            { onLink("$FILES/LICENSES/Apache-2.0.txt") }
        )
        LinkSetting(
            stringResource(R.string.about_fonts_license),
            { onLink("$FILES/LICENSES/OFL-1.1.txt") }
        )
        LinkSetting(
            stringResource(R.string.about_reuse),
            { onLink("$FILES/REUSE.toml") }
        )
    }
}

@Composable
private fun Privacy() = Column(
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
) {
    Text(stringResource(R.string.privacy_library))
    Text(stringResource(R.string.privacy_plugins))
    Text(stringResource(R.string.privacy_updates))
    if (BuildConfig.BUILD_TYPE in listOf("offline", "debug")) {
        Text(stringResource(R.string.privacy_translation))
    }
}
