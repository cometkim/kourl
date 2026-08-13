@file:JvmName("JavaUriInterop")

package io.github.cometkim.kourl

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.serializer
import java.net.URI
import java.net.URISyntaxException

/** Decodes the query component of [uri]. A URI without a query decodes as empty. */
public fun <T> UrlQuery.decodeFromUri(deserializer: DeserializationStrategy<T>, uri: URI): T =
    decodeFromString(deserializer, uri.rawQuery.orEmpty())

/** Decodes the query component of [uri] using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.decodeFromUri(uri: URI): T =
    decodeFromUri(serializersModule.serializer(), uri)

/** Decodes the path component of [uri] against this format's template. */
public fun <T> UrlPath.decodeFromUri(deserializer: DeserializationStrategy<T>, uri: URI): T =
    decodeFromPath(deserializer, uri.rawPath.orEmpty())

/** Decodes the path component of [uri] using a serializer retrieved from the module. */
public inline fun <reified T> UrlPath.decodeFromUri(uri: URI): T =
    decodeFromUri(serializersModule.serializer(), uri)

/** Decodes the path and query components of [uri]. */
public fun <T> UrlFormat.decodeFromUri(deserializer: DeserializationStrategy<T>, uri: URI): T =
    decodeFromUrl(deserializer, uri.toString())

/** Decodes the path and query components of [uri] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.decodeFromUri(uri: URI): T =
    decodeFromUri(serializersModule.serializer(), uri)

/** Encodes [value] to a [URI]. Relative unless a `baseUrl` is configured. */
public fun <T> UrlFormat.encodeToUri(serializer: SerializationStrategy<T>, value: T): URI {
    val url = encodeToUrl(serializer, value)
    return try {
        URI(url)
    } catch (e: URISyntaxException) {
        throw UrlSerializationException("Encoded URL '$url' is not a valid URI", e)
    }
}

/** Encodes [value] to a [URI] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.encodeToUri(value: T): URI =
    encodeToUri(serializersModule.serializer(), value)
