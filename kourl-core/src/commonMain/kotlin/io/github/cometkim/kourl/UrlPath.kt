package io.github.cometkim.kourl

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.StringFormat
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer

/**
 * A [StringFormat] bound to a path template that serializes `@Serializable`
 * classes to and from URL paths.
 *
 * ```kotlin
 * @Serializable
 * data class UserRepo(val owner: String, val repo: String)
 *
 * val format = UrlPath("/repos/{owner}/{repo}")
 * format.encodeToPath(UserRepo("cometkim", "kourl"))  // "/repos/cometkim/kourl"
 * format.decodeFromPath<UserRepo>("/repos/cometkim/kourl")
 * ```
 *
 * Every property of the class must appear as a `{variable}` in the template;
 * use [UrlFormat] when extra properties should become the query string.
 * Path variables are always encoded, even when equal to their default value,
 * and must not be null or collections.
 */
public class UrlPath(
    template: String,
    override val serializersModule: SerializersModule = EmptySerializersModule(),
) : StringFormat {

    private val urlTemplate = UrlTemplate(template)

    /** The path template this format was created with. */
    public val template: String get() = urlTemplate.template

    /** Encodes [value] to a percent-encoded path following the template. */
    public fun <T> encodeToPath(serializer: SerializationStrategy<T>, value: T): String {
        val split = encodeSplitFields(serializer, value, urlTemplate, serializersModule, encodeDefaults = true)
        if (split.query.isNotEmpty()) {
            throw UrlSerializationException(
                "Properties ${split.query.map { "'${it.key}'" }} are not present in path template " +
                    "'$template'; use UrlFormat to encode extra properties into the query string",
            )
        }
        return urlTemplate.render(split.path::getValue)
    }

    /**
     * Decodes [path] by matching it against the template. Throws
     * [UrlSerializationException] when the path does not match.
     *
     * [path] must be in its percent-encoded form, as produced by
     * `URI.rawPath`, Ktor `Url.encodedPath`, or WHATWG `url.pathname`;
     * variable segments are decoded after template matching.
     */
    public fun <T> decodeFromPath(deserializer: DeserializationStrategy<T>, path: String): T {
        val matched = urlTemplate.match(path) ?: throw UrlSerializationException(
            "Path '$path' does not match template '$template'",
        )
        val params = matched.map { (name, rawValue) -> pathParam(name, rawValue) }
        return decodeUrlParams(UrlParamsDecoder(serializersModule, params, ignoreUnknownKeys = false), deserializer)
    }

    override fun <T> encodeToString(serializer: SerializationStrategy<T>, value: T): String =
        encodeToPath(serializer, value)

    override fun <T> decodeFromString(deserializer: DeserializationStrategy<T>, string: String): T =
        decodeFromPath(deserializer, string)
}

/** Encodes [value] to a path using a serializer retrieved from the module. */
public inline fun <reified T> UrlPath.encodeToPath(value: T): String =
    encodeToPath(serializersModule.serializer(), value)

/** Decodes [path] using a serializer retrieved from the module. */
public inline fun <reified T> UrlPath.decodeFromPath(path: String): T =
    decodeFromPath(serializersModule.serializer(), path)
