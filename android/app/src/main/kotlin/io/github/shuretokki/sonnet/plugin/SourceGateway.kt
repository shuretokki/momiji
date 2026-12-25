package io.github.shuretokki.sonnet.plugin

/** Work that a screen asks of one installed plugin. */
internal interface SourceGateway {
    suspend fun <T> use(block: suspend (PluginSource) -> T): T

    suspend fun saveHost(host: String, allowed: Boolean)
}

internal class InstalledSource(
    private val sources: Sources,
    private val library: PluginLibrary,
    private val key: SourceKey
) : SourceGateway {
    override suspend fun <T> use(
        block: suspend (PluginSource) -> T
    ): T = sources.use(key, block)

    override suspend fun saveHost(host: String, allowed: Boolean) {
        val _ =
            library.setHostAllowed(key.listUrl, key.id, host, allowed)
    }
}
