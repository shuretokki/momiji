package io.github.shuretokki.momiji.plugin

/** Give a screen access to one installed plugin and its permissions. */
internal interface SourceGateway {
    val key: SourceKey

    /**
     * Run an operation with this installed plugin's loaded source.
     *
     * @param block Work to perform with a source owned by this gateway.
     * @return Value produced by this operation.
     */
    suspend fun <T> use(block: suspend (PluginSource) -> T): T

    /**
     * Save a host decision for later calls to this source.
     *
     * @param host Base domain that needs a permission decision.
     * @param allowed Whether this source may reach that domain.
     */
    suspend fun saveHost(host: String, allowed: Boolean)
}

internal class InstalledSource(
    private val sources: Sources,
    private val library: PluginLibrary,
    override val key: SourceKey
) : SourceGateway {
    override suspend fun <T> use(
        block: suspend (PluginSource) -> T
    ): T = sources.use(key, block)

    override suspend fun saveHost(host: String, allowed: Boolean) {
        val _ = library.edit(key) {
            it.copy(hosts = it.hosts.answered(host, allowed))
        }
    }
}
