package io.github.cometkim.kourl.ktor

import io.github.cometkim.kourl.UrlFormat
import io.github.cometkim.kourl.UrlPath
import io.github.cometkim.kourl.UrlQuery
import io.ktor.http.Parameters
import io.ktor.http.Url
import io.ktor.util.flattenEntries
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.serializer

/**
 * Decodes from Ktor [Parameters], as exposed by `call.request.queryParameters`
 * on the server or `URLBuilder.parameters` on the client.
 */
public fun <T> UrlQuery.decodeFromParameters(deserializer: DeserializationStrategy<T>, parameters: Parameters): T =
    decodeFromPairs(deserializer, parameters.flattenEntries())

/** Decodes from Ktor [Parameters] using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.decodeFromParameters(parameters: Parameters): T =
    decodeFromParameters(serializersModule.serializer(), parameters)

/** Encodes [value] to Ktor [Parameters], letting Ktor handle the URL encoding. */
public fun <T> UrlQuery.encodeToParameters(serializer: SerializationStrategy<T>, value: T): Parameters {
    val pairs = encodeToPairs(serializer, value)
    return Parameters.build {
        for ((key, item) in pairs) {
            append(key, item)
        }
    }
}

/** Encodes [value] to Ktor [Parameters] using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.encodeToParameters(value: T): Parameters =
    encodeToParameters(serializersModule.serializer(), value)

/** Decodes the path component of a Ktor [Url] against this format's template. */
public fun <T> UrlPath.decodeFromUrl(deserializer: DeserializationStrategy<T>, url: Url): T =
    decodeFromPath(deserializer, url.encodedPath)

/** Decodes the path component of a Ktor [Url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlPath.decodeFromUrl(url: Url): T =
    decodeFromUrl(serializersModule.serializer(), url)

/** Decodes the path and query components of a Ktor [Url]. */
public fun <T> UrlFormat.decodeFromUrl(deserializer: DeserializationStrategy<T>, url: Url): T =
    decodeFromUrl(deserializer, url.toString())

/** Decodes the path and query components of a Ktor [Url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.decodeFromUrl(url: Url): T =
    decodeFromUrl(serializersModule.serializer(), url)

/**
 * Encodes [value] to a Ktor [Url].
 *
 * Ktor [Url]s are always absolute; configure a `baseUrl` on the format,
 * otherwise Ktor resolves the result against `http://localhost`.
 */
public fun <T> UrlFormat.encodeToKtorUrl(serializer: SerializationStrategy<T>, value: T): Url =
    Url(encodeToUrl(serializer, value))

/** Encodes [value] to a Ktor [Url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.encodeToKtorUrl(value: T): Url =
    encodeToKtorUrl(serializersModule.serializer(), value)
