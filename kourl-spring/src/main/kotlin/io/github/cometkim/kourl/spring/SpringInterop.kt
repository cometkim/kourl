package io.github.cometkim.kourl.spring

import io.github.cometkim.kourl.UrlFormat
import io.github.cometkim.kourl.UrlQuery
import io.github.cometkim.kourl.UrlSerializationException
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.serializer
import org.springframework.util.LinkedMultiValueMap
import org.springframework.util.MultiValueMap
import org.springframework.web.util.UriComponents
import org.springframework.web.util.UriComponentsBuilder

/**
 * Decodes from a Spring [MultiValueMap], as bound by
 * `@RequestParam MultiValueMap<String, String>` in a controller or exposed by
 * `ServerHttpRequest.getQueryParams()`.
 */
public fun <T> UrlQuery.decodeFromQueryParams(
    deserializer: DeserializationStrategy<T>,
    queryParams: MultiValueMap<String, String>,
): T = decodeFromPairs(deserializer, queryParams.flatMap { (key, values) -> values.map { key to it } })

/** Decodes from a Spring [MultiValueMap] using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.decodeFromQueryParams(queryParams: MultiValueMap<String, String>): T =
    decodeFromQueryParams(serializersModule.serializer(), queryParams)

/** Encodes [value] to a Spring [MultiValueMap] with plain (not yet encoded) values. */
public fun <T> UrlQuery.encodeToQueryParams(
    serializer: SerializationStrategy<T>,
    value: T,
): MultiValueMap<String, String> {
    val queryParams = LinkedMultiValueMap<String, String>()
    for ((key, item) in encodeToPairs(serializer, value)) {
        queryParams.add(key, item)
    }
    return queryParams
}

/** Encodes [value] to a Spring [MultiValueMap] using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.encodeToQueryParams(value: T): MultiValueMap<String, String> =
    encodeToQueryParams(serializersModule.serializer(), value)

/**
 * Decodes the path and query of [components]. Works with both encoded and
 * unencoded components; the URI string is taken as-is.
 */
public fun <T> UrlFormat.decodeFromUriComponents(
    deserializer: DeserializationStrategy<T>,
    components: UriComponents,
): T = decodeFromUrl(deserializer, components.toUriString())

/** Decodes [components] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.decodeFromUriComponents(components: UriComponents): T =
    decodeFromUriComponents(serializersModule.serializer(), components)

/**
 * Encodes [value] to Spring [UriComponents] marked as already encoded, ready
 * for `toUri()`, `toUriString()`, or expansion into a `WebClient`/`RestClient`
 * request.
 */
public fun <T> UrlFormat.encodeToUriComponents(serializer: SerializationStrategy<T>, value: T): UriComponents {
    val url = encodeToUrl(serializer, value)
    return try {
        UriComponentsBuilder.fromUriString(url).build(true)
    } catch (e: IllegalArgumentException) {
        throw UrlSerializationException("Encoded URL '$url' is not accepted by UriComponentsBuilder", e)
    }
}

/** Encodes [value] to Spring [UriComponents] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.encodeToUriComponents(value: T): UriComponents =
    encodeToUriComponents(serializersModule.serializer(), value)
