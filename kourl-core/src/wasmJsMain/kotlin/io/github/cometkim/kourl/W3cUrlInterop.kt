package io.github.cometkim.kourl

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.serializer

/**
 * Minimal binding of the global WHATWG `URL` class, available in browsers and
 * Node.js. Declared here because the Kotlin/Wasm standard library does not
 * bundle browser APIs (they live in the separate `kotlinx-browser` library,
 * which kourl does not depend on).
 */
public external class URL {
    public constructor(url: String)
    public constructor(url: String, base: String)

    public val href: String
    public val pathname: String
    public val search: String
}

/** Decodes the query component of [url]. */
public fun <T> UrlQuery.decodeFromUrl(deserializer: DeserializationStrategy<T>, url: URL): T =
    decodeFromString(deserializer, url.search)

/** Decodes the query component of [url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.decodeFromUrl(url: URL): T =
    decodeFromUrl(serializersModule.serializer(), url)

/** Decodes the path component of [url] against this format's template. */
public fun <T> UrlPath.decodeFromUrl(deserializer: DeserializationStrategy<T>, url: URL): T =
    decodeFromPath(deserializer, url.pathname)

/** Decodes the path component of [url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlPath.decodeFromUrl(url: URL): T =
    decodeFromUrl(serializersModule.serializer(), url)

/** Decodes the path and query components of [url]. */
public fun <T> UrlFormat.decodeFromUrl(deserializer: DeserializationStrategy<T>, url: URL): T =
    decodeFromUrl(deserializer, url.href)

/** Decodes the path and query components of [url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.decodeFromUrl(url: URL): T =
    decodeFromUrl(serializersModule.serializer(), url)

/**
 * Encodes [value] to a WHATWG [URL].
 *
 * WHATWG URLs are always absolute, so the format must have a `baseUrl`
 * configured; otherwise the URL constructor rejects the relative result.
 */
public fun <T> UrlFormat.encodeToW3cUrl(serializer: SerializationStrategy<T>, value: T): URL {
    val url = encodeToUrl(serializer, value)
    return try {
        URL(url)
    } catch (e: Throwable) {
        throw UrlSerializationException(
            "Encoded URL '$url' was rejected by the URL constructor; " +
                "is a 'baseUrl' configured on this UrlFormat?",
            e,
        )
    }
}

/** Encodes [value] to a WHATWG [URL] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.encodeToW3cUrl(value: T): URL =
    encodeToW3cUrl(serializersModule.serializer(), value)
