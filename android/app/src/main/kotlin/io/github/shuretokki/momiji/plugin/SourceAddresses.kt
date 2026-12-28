package io.github.shuretokki.momiji.plugin

import kotlinx.serialization.Serializable

/**
 * Identify a chapter within its source.
 *
 * @property text Identifier from a chapter link, in that source's
 *     format.
 */
@Serializable
@JvmInline
value class ChapterPath(val text: String)

/**
 * Identify a novel within its source.
 *
 * @property text Identifier from a novel link, in that source's format.
 */
@Serializable
@JvmInline
value class NovelPath(val text: String)

/**
 * Identify a plugin's main site for display and host permissions.
 *
 * @property text Site address as supplied by a plugin list or file.
 */
@Serializable
@JvmInline
value class PluginSite(val text: String)
