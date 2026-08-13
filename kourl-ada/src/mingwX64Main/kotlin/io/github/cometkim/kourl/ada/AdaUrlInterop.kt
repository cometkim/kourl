package io.github.cometkim.kourl.ada

import io.github.cometkim.kourl.UrlFormat
import io.github.cometkim.kourl.UrlPath
import io.github.cometkim.kourl.UrlQuery
import io.github.cometkim.kourl.UrlSerializationException
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.serializer
import com.adaurl.Url as AdaUrl

/**
 * Decodes the query component of [url], an [AdaUrl][com.adaurl.Url] parsed by
 * the WHATWG-compliant Ada parser.
 */
public fun <T> UrlQuery.decodeFromAdaUrl(deserializer: DeserializationStrategy<T>, url: AdaUrl): T =
    decodeFromString(deserializer, url.search)

/** Decodes the query component of [url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.decodeFromAdaUrl(url: AdaUrl): T =
    decodeFromAdaUrl(serializersModule.serializer(), url)

/** Decodes the path component of [url] against this format's template. */
public fun <T> UrlPath.decodeFromAdaUrl(deserializer: DeserializationStrategy<T>, url: AdaUrl): T =
    decodeFromPath(deserializer, url.pathname)

/** Decodes the path component of [url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlPath.decodeFromAdaUrl(url: AdaUrl): T =
    decodeFromAdaUrl(serializersModule.serializer(), url)

/** Decodes the path and query components of [url]. */
public fun <T> UrlFormat.decodeFromAdaUrl(deserializer: DeserializationStrategy<T>, url: AdaUrl): T =
    decodeFromUrl(deserializer, url.href)

/** Decodes the path and query components of [url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.decodeFromAdaUrl(url: AdaUrl): T =
    decodeFromAdaUrl(serializersModule.serializer(), url)

/**
 * Encodes [value] and parses the result with Ada, returning a validated,
 * normalized WHATWG URL.
 *
 * WHATWG URLs are always absolute: either configure a `baseUrl` on this
 * format or pass a [base] to resolve the relative result against.
 *
 * The returned [AdaUrl][com.adaurl.Url] owns native memory — close it, for
 * example with `use { }`.
 */
public fun <T> UrlFormat.encodeToAdaUrl(
    serializer: SerializationStrategy<T>,
    value: T,
    base: String? = null,
): AdaUrl {
    val url = encodeToUrl(serializer, value)
    return AdaUrl.parse(url, base) ?: throw UrlSerializationException(
        "Encoded URL '$url' was rejected by the Ada parser" +
            (base?.let { " (base '$it')" } ?: "; is a 'baseUrl' configured on this UrlFormat?"),
    )
}

/** Encodes [value] to an [AdaUrl][com.adaurl.Url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.encodeToAdaUrl(value: T, base: String? = null): AdaUrl =
    encodeToAdaUrl(serializersModule.serializer(), value, base)
