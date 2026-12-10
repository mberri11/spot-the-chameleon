package com.simobr.spotthechameleon.core.data.store

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.time.DateTimeException

/**
 * A typed DataStore file as JSON (kotlinx.serialization, no protobuf). Anything that does not
 * decode is a [CorruptionException]; the store's ReplaceFileCorruptionHandler then writes defaults.
 */
class JsonFileSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
) : Serializer<T> {

    override suspend fun readFrom(input: InputStream): T {
        val text = input.readBytes().decodeToString()
        return try {
            JSON.decodeFromString(serializer, text)
        } catch (e: SerializationException) {
            throw CorruptionException("unreadable ${serializer.descriptor.serialName}", e)
        } catch (e: IllegalArgumentException) {
            throw CorruptionException("unreadable ${serializer.descriptor.serialName}", e)
        } catch (e: DateTimeException) {
            throw CorruptionException("bad date in ${serializer.descriptor.serialName}", e)
        }
    }

    override suspend fun writeTo(t: T, output: OutputStream) {
        output.write(JSON.encodeToString(serializer, t).encodeToByteArray())
    }

    private companion object {
        /** Unknown keys are ignored so a field removed in a later version does not wipe the file. */
        val JSON = Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }
    }
}
