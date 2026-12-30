package io.github.shuretokki.momiji.settings

import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Mode
import io.github.shuretokki.momiji.appearance.Typeface
import io.github.shuretokki.momiji.appearance.textPercents
import io.github.shuretokki.momiji.reader.ReaderAlignment
import io.github.shuretokki.momiji.reader.ReaderSettings
import io.github.shuretokki.momiji.reader.comic.comicGapDp
import io.github.shuretokki.momiji.reader.comic.comicWidthPercent
import io.github.shuretokki.momiji.reader.customHueDeg
import io.github.shuretokki.momiji.reader.readerMarginDp
import io.github.shuretokki.momiji.reader.readerTextSizeSp
import io.kotest.property.Arb
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map

/**
 * One field of a settings section as a backup file might hold it.
 *
 * @property key Field name, with a dot before a nested name.
 * @property raw JSON text for this field.
 * @property apply Change that a valid value makes. Junk makes none.
 */
internal class HostileField<S>(
    val key: String,
    val raw: String,
    val apply: (S) -> S
) {
    override fun toString() = "$key=$raw"
}

// JSON that no number, flag or name field accepts.
private val broken = listOf("\"Future\"", "{}", "[1]", "\"\"")
private val badNumbers = broken + listOf(
    "null",
    "true",
    "\"20\"",
    "-1",
    "100000",
    "1e400",
    "NaN",
    "99999999999999999999"
)
private val badFlags = broken + listOf("null", "1", "\"true\"")
private val badNames = broken + listOf("null", "true", "7")
private val badOptionalNames = broken + listOf("true", "7")

private fun <S, T> field(
    key: String,
    valid: Arb<T>,
    junk: List<String>,
    set: S.(T) -> S,
    encode: (T) -> String = { "$it" }
): Arb<HostileField<S>> = Arb.choice(
    valid.map { value ->
        HostileField<S>(key, encode(value)) { it.set(value) }
    },
    Arb.element(junk).map { raw -> HostileField<S>(key, raw) { it } }
)

private fun quoted(value: Any?) = value?.let { "\"$it\"" } ?: "null"

private fun <S> section(vararg fields: Arb<HostileField<S>>) =
    Arb.list(Arb.choice(fields.toList()), 0..2 * fields.size).map {
        it.distinctBy(HostileField<S>::key)
    }

/** Appearance fields, some valid and some junk. */
internal val hostileAppearance = section(
    field<Appearance, Mode>(
        "mode",
        Arb.enum<Mode>(),
        badNames,
        { copy(mode = it) },
        ::quoted
    ),
    field<Appearance, Int>(
        "textPercent",
        Arb.int(textPercents),
        badNumbers,
        { copy(textPercent = it) }
    ),
    field<Appearance, Boolean>(
        "lessMotion",
        Arb.boolean(),
        badFlags,
        { copy(lessMotion = it) }
    ),
    field<Appearance, Typeface?>(
        "font",
        Arb.element(Typeface.entries + null),
        badOptionalNames,
        { copy(font = it) },
        ::quoted
    ),
    field<Appearance, Int>(
        "unknownField",
        Arb.int(),
        broken,
        { this }
    )
)

private val tenths = Arb.int(12..24).map { it / 10f }

/** Reader and comic fields, some valid and some junk. */
internal val hostileReader = section(
    field<ReaderSettings, Int>(
        "textSizeSp",
        Arb.int(readerTextSizeSp),
        badNumbers,
        { copy(textSizeSp = it) }
    ),
    field<ReaderSettings, Float>(
        "lineSpacing",
        tenths,
        badNumbers,
        { copy(lineSpacing = it) }
    ),
    field<ReaderSettings, Int>(
        "marginDp",
        Arb.int(readerMarginDp),
        badNumbers,
        { copy(marginDp = it) }
    ),
    field<ReaderSettings, Boolean>(
        "fullScreen",
        Arb.boolean(),
        badFlags,
        { copy(fullScreen = it) }
    ),
    field<ReaderSettings, ReaderAlignment?>(
        "edges",
        Arb.element(ReaderAlignment.entries + null),
        badOptionalNames,
        { copy(alignment = it) },
        ::quoted
    ),
    field<ReaderSettings, Int>(
        "comic.widthPercent",
        Arb.int(comicWidthPercent),
        badNumbers,
        { copy(comic = comic.copy(widthPercent = it)) }
    ),
    field<ReaderSettings, Int>(
        "comic.gapDp",
        Arb.int(comicGapDp),
        badNumbers,
        { copy(comic = comic.copy(gapDp = it)) }
    ),
    field<ReaderSettings, Int>(
        "custom.hueDeg",
        Arb.int(customHueDeg),
        badNumbers,
        { copy(custom = custom.copy(hueDeg = it)) }
    ),
    // a backup must never change what this device learned.
    field<ReaderSettings, Boolean>(
        "knowsControls",
        Arb.boolean(),
        badFlags,
        { this }
    )
)

/**
 * Write entries as one JSON object, grouping nested names.
 *
 * @param entries Fields with unique keys.
 * @return JSON object text.
 */
internal fun <S> json(entries: List<HostileField<S>>): String {
    val parts = entries.groupBy { it.key.substringBefore('.') }
        .map { (name, group) ->
            val value = if ('.' in group.first().key) {
                group.joinToString(",", "{", "}") {
                    "\"${it.key.substringAfter('.')}\":${it.raw}"
                }
            } else {
                group.single().raw
            }
            "\"$name\":$value"
        }
    return parts.joinToString(",", "{", "}")
}
