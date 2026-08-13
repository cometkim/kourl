package io.github.cometkim.kourl

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.StringFormat
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer

/**
 * Immutable configuration shared by [UrlQuery] and [UrlFormat].
 */
public class UrlQueryConfiguration internal constructor(
    public val encodeDefaults: Boolean = false,
    public val ignoreUnknownKeys: Boolean = false,
    public val arrayMode: ArrayMode = ArrayMode.Repeat,
) {
    override fun toString(): String =
        "UrlQueryConfiguration(encodeDefaults=$encodeDefaults, " +
            "ignoreUnknownKeys=$ignoreUnknownKeys, arrayMode=$arrayMode)"
}

/**
 * A [StringFormat] that serializes `@Serializable` classes to and from URL
 * query strings.
 *
 * ```kotlin
 * @Serializable
 * data class SearchQuery(val q: String, val page: Int = 1)
 *
 * UrlQuery.encodeToString(SearchQuery("kotlin", page = 2)) // "q=kotlin&page=2"
 * UrlQuery.decodeFromString<SearchQuery>("q=kotlin")       // SearchQuery("kotlin", page = 1)
 * ```
 *
 * Supported property shapes: primitives, enums (using their `@SerialName`),
 * inline value classes, nullables of those, and lists of those. Null values
 * are omitted. Defaults are omitted unless [UrlQueryBuilder.encodeDefaults]
 * is enabled. Unknown keys fail decoding unless
 * [UrlQueryBuilder.ignoreUnknownKeys] is enabled.
 *
 * The default instance is available as the [UrlQuery] companion; customized
 * instances are created with the [UrlQuery] builder function:
 *
 * ```kotlin
 * val format = UrlQuery { arrayMode = ArrayMode.CommaSeparated }
 * ```
 */
public sealed class UrlQuery(
    public val configuration: UrlQueryConfiguration,
    override val serializersModule: SerializersModule,
) : StringFormat {

    /** The default query format: strict keys, omitted defaults, repeated-key arrays. */
    public companion object Default : UrlQuery(UrlQueryConfiguration(), EmptySerializersModule())

    /**
     * Encodes [value] to a percent-encoded query string, without a leading `?`.
     */
    final override fun <T> encodeToString(serializer: SerializationStrategy<T>, value: T): String =
        renderQueryString(encodeToFields(serializer, value), configuration.arrayMode)

    /**
     * Decodes [string], a percent-encoded query string. A leading `?` is
     * tolerated and `+` is decoded as a space.
     *
     * The input must still be percent-encoded (for example `URI.rawQuery` or
     * WHATWG `url.search`). For values a framework has already decoded, use
     * [decodeFromPairs] instead — passing them here would decode them twice.
     */
    final override fun <T> decodeFromString(deserializer: DeserializationStrategy<T>, string: String): T =
        decodeParams(deserializer, parseQueryString(string, configuration.arrayMode))

    /**
     * Encodes [value] to plain (not percent-encoded) key/value pairs, for
     * handing to APIs that do their own encoding, such as Ktor `Parameters`
     * or Spring `MultiValueMap`.
     */
    public fun <T> encodeToPairs(serializer: SerializationStrategy<T>, value: T): List<Pair<String, String>> =
        fieldsToPairs(encodeToFields(serializer, value), configuration.arrayMode)

    /**
     * Decodes from plain (already percent-decoded) key/value pairs, as
     * provided by web frameworks that pre-parse the query string.
     */
    public fun <T> decodeFromPairs(deserializer: DeserializationStrategy<T>, pairs: List<Pair<String, String>>): T =
        decodeParams(deserializer, pairs.map { (key, value) -> decodedQueryParam(key, value, configuration.arrayMode) })

    private fun <T> encodeToFields(serializer: SerializationStrategy<T>, value: T): List<EncodedField> {
        val encoder = UrlFieldsEncoder(serializersModule, configuration.encodeDefaults)
        encoder.encodeSerializableValue(serializer, value)
        return encoder.fields
    }

    private fun <T> decodeParams(deserializer: DeserializationStrategy<T>, params: List<QueryParam>): T =
        decodeUrlParams(UrlParamsDecoder(serializersModule, params, configuration.ignoreUnknownKeys), deserializer)
}

/**
 * Creates a customized [UrlQuery] instance, optionally inheriting settings
 * [from] another instance.
 */
public fun UrlQuery(
    from: UrlQuery = UrlQuery.Default,
    builderAction: UrlQueryBuilder.() -> Unit,
): UrlQuery {
    val builder = UrlQueryBuilder(from)
    builder.builderAction()
    return UrlQueryImpl(builder.buildConfiguration(), builder.serializersModule)
}

/** Mutable settings for building a [UrlQuery] instance. */
public class UrlQueryBuilder internal constructor(from: UrlQuery) {
    /** Encode properties equal to their default value. `false` by default. */
    public var encodeDefaults: Boolean = from.configuration.encodeDefaults

    /** Ignore query keys that do not map to any property. `false` by default. */
    public var ignoreUnknownKeys: Boolean = from.configuration.ignoreUnknownKeys

    /** Collection representation, see [ArrayMode]. [ArrayMode.Repeat] by default. */
    public var arrayMode: ArrayMode = from.configuration.arrayMode

    /** Module with contextual and polymorphic serializers. */
    public var serializersModule: SerializersModule = from.serializersModule

    internal fun buildConfiguration(): UrlQueryConfiguration =
        UrlQueryConfiguration(encodeDefaults, ignoreUnknownKeys, arrayMode)
}

private class UrlQueryImpl(
    configuration: UrlQueryConfiguration,
    serializersModule: SerializersModule,
) : UrlQuery(configuration, serializersModule)

/** Encodes [value] to plain key/value pairs using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.encodeToPairs(value: T): List<Pair<String, String>> =
    encodeToPairs(serializersModule.serializer(), value)

/** Decodes plain key/value pairs using a serializer retrieved from the module. */
public inline fun <reified T> UrlQuery.decodeFromPairs(pairs: List<Pair<String, String>>): T =
    decodeFromPairs(serializersModule.serializer(), pairs)
