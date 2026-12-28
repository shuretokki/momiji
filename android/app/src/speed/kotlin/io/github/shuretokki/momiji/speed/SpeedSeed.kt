package io.github.shuretokki.momiji.speed

import io.github.shuretokki.momiji.library.CheckRate
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.novelStore
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.OWN_FILES
import io.github.shuretokki.momiji.plugin.PluginFile
import io.github.shuretokki.momiji.plugin.PluginSite
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.reader.updateReaderSettings
import io.github.shuretokki.momiji.runtime.MomijiApplication

private const val SAVED_TITLE_COUNT = 20

internal suspend fun MomijiApplication.seedSpeedContent() {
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
