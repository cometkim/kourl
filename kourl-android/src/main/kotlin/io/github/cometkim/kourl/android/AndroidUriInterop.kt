package io.github.cometkim.kourl.android

import android.net.Uri
import io.github.cometkim.kourl.UrlFormat
import io.github.cometkim.kourl.UrlPath
import io.github.cometkim.kourl.UrlQuery
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.serializer

/** Decodes the query component of [uri]. A URI without a query decodes as empty. */
public fun <T> UrlQuery.decodeFromUri(deserializer: DeserializationStrategy<T>, uri: Uri): T =
    decodeFromString(deserializer, uri.encodedQuery.orEmpty())

/** Decodes the query component of [uri] using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.decodeFromUri(uri: Uri): T =
    decodeFromUri(serializersModule.serializer(), uri)

/** Decodes the path component of [uri] against this format's template. */
public fun <T> UrlPath.decodeFromUri(deserializer: DeserializationStrategy<T>, uri: Uri): T =
    decodeFromPath(deserializer, uri.encodedPath.orEmpty())

/** Decodes the path component of [uri] using a serializer retrieved from the module. */
public inline fun <reified T> UrlPath.decodeFromUri(uri: Uri): T =
    decodeFromUri(serializersModule.serializer(), uri)

/**
 * Decodes the path and query components of [uri] — for example an incoming
 * deep link from an `Intent`.
 */
public fun <T> UrlFormat.decodeFromUri(deserializer: DeserializationStrategy<T>, uri: Uri): T =
    decodeFromUrl(deserializer, uri.toString())

/** Decodes the path and query components of [uri] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.decodeFromUri(uri: Uri): T =
    decodeFromUri(serializersModule.serializer(), uri)

/** Encodes [value] to an [android.net.Uri]. Relative unless a `baseUrl` is configured. */
public fun <T> UrlFormat.encodeToUri(serializer: SerializationStrategy<T>, value: T): Uri =
    Uri.parse(encodeToUrl(serializer, value))

/** Encodes [value] to an [android.net.Uri] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.encodeToUri(value: T): Uri =
    encodeToUri(serializersModule.serializer(), value)
