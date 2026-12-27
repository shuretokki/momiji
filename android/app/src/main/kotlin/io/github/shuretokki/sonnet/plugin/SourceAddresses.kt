package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class ChapterPath(val text: String)

@Serializable
@JvmInline
value class NovelPath(val text: String)

@Serializable
@JvmInline
value class PluginSite(val text: String)
