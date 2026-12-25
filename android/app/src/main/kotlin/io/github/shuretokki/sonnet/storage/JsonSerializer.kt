package io.github.shuretokki.sonnet.storage

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.CharacterCodingException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}

internal class JsonSerializer<T>(
    override val defaultValue: T,
    private val codec: KSerializer<T>,
    private val label: String
) : Serializer<T> {
    override suspend fun readFrom(input: InputStream): T = try {
        val buf = input.readBytes()
        val text = buf.decodeToString(throwOnInvalidSequence = true)
        json.decodeFromString(codec, text)
    } catch (err: SerializationException) {
        throw CorruptionException("Invalid $label JSON", err)
    } catch (err: CharacterCodingException) {
        throw CorruptionException("Invalid $label UTF-8", err)
    }

    override suspend fun writeTo(t: T, output: OutputStream) {
        output.write(json.encodeToString(codec, t).encodeToByteArray())
        // without a flush, DataStore 1.3 can lose writes on power loss.
        // see https://issuetracker.google.com/346197747
        output.flush()
    }
}
