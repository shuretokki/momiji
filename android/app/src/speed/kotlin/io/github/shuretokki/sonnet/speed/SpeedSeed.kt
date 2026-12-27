package io.github.shuretokki.sonnet.speed

import io.github.shuretokki.sonnet.library.CheckRate
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.novelStore
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.OWN_FILES
import io.github.shuretokki.sonnet.plugin.PluginFile
import io.github.shuretokki.sonnet.plugin.PluginSite
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.reader.updateReaderSettings
import io.github.shuretokki.sonnet.runtime.SonnetApplication

private const val SAVED_TITLE_COUNT = 20

internal suspend fun SonnetApplication.seedSpeedContent() {
    val file = PluginFile(
        id = "speed-samples",
        name = "Speed Samples",
        site = PluginSite("https://speed.example"),
        lang = "en",
        version = "1.0.0",
        code = speedPlugin()
    )
    val src = pluginLibrary.install(
        OWN_FILES,
        file.entry(),
        text = file.code
    ).plugin.source
    val titles = listOf(
        "long" to "A Long Novel",
        "comic" to "B Sample Comic",
        "text" to "C Text Sample"
    )
    val extra = List(SAVED_TITLE_COUNT - titles.size) { i ->
        "saved-$i" to "Saved Sample ${i + 1}"
    }
    val novels = (titles + extra).map { (path, name) ->
        NovelRecord(
            NovelKey(src, NovelPath("/$path")),
            name,
            file.name,
            saved = true
        )
    }
    val _ = novelStore.updateData { NovelShelf(novels, CheckRate.Off) }
    updateReaderSettings { it.copy(knowsControls = true) }
}
