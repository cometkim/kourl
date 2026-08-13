package io.github.cometkim.kourl

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.StringFormat
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer

/**
 * A [StringFormat] that serializes a whole URL payload — path variables and
 * query parameters together — as a single `@Serializable` class.
 *
 * Properties matching a `{variable}` in the path template are rendered into
 * the path; all remaining properties become the query string:
 *
 * ```kotlin
 * @Serializable
 * data class RepoIssues(
 *     val owner: String,
 *     val repo: String,
 *     val state: String = "open",
 *     val page: Int = 1,
 * )
 *
 * val format = UrlFormat("/repos/{owner}/{repo}/issues")
 * format.encodeToUrl(RepoIssues("cometkim", "kourl", page = 2))
 * // "/repos/cometkim/kourl/issues?page=2"
 * format.decodeFromUrl<RepoIssues>("https://api.github.com/repos/cometkim/kourl/issues?page=2")
 * ```
 *
 * Decoding accepts a relative reference or an absolute URL; scheme, authority,
 * and fragment are ignored, only the path and query are read. Encoding
 * produces a relative reference unless [UrlFormatBuilder.baseUrl] is set.
 *
 * ### Parsing contract
 *
 * kourl is the serialization layer on top of a URL parser, not the parser.
 * [decodeFromUrl] splits its input into components per RFC 3986 and
 * percent-decodes them — it performs no WHATWG normalization (no `\` to `/`
 * folding, no dot-segment removal, no IDN) and no validation of authority.
 * For untrusted or absolute URLs, parse with the URL type of your
 * environment first and use the matching adapter: `decodeFromUri` on the
 * JVM and Android, the `decodeFromUrl` overloads of the Ktor and JS/Wasm
 * interop, or `decodeFromAdaUrl` from the `kourl-ada` module.
 */
public class UrlFormat internal constructor(
    template: String,
    public val configuration: UrlQueryConfiguration,
    public val baseUrl: String?,
    override val serializersModule: SerializersModule,
) : StringFormat {

    private val urlTemplate = UrlTemplate(template)

    /** The path template this format was created with. */
    public val template: String get() = urlTemplate.template

    /** Encodes [value] to a percent-encoded URL string. */
    public fun <T> encodeToUrl(serializer: SerializationStrategy<T>, value: T): String {
        val split = encodeSplitFields(serializer, value, urlTemplate, serializersModule, configuration.encodeDefaults)
        val path = urlTemplate.render(split.path::getValue)
        val query = renderQueryString(split.query, configuration.arrayMode)
        return buildString {
            if (baseUrl != null) append(baseUrl.removeSuffix("/"))
            append(path)
            if (query.isNotEmpty()) {
                append('?')
                append(query)
            }
        }
    }

    /**
     * Decodes [url], a relative reference or absolute URL, by matching its
     * path against the template and reading the remaining properties from its
     * query string.
     *
     * [url] must still be percent-encoded. The input is split per RFC 3986
     * without normalization or validation; prefer the platform adapters for
     * untrusted input (see the class documentation).
     */
    public fun <T> decodeFromUrl(deserializer: DeserializationStrategy<T>, url: String): T {
        val parts = splitUrl(url)
        val matched = urlTemplate.match(parts.path) ?: throw UrlSerializationException(
            "Path '${parts.path}' does not match template '$template'",
        )
        val params = matched.map { (name, rawValue) -> pathParam(name, rawValue) } +
            (parts.query?.let { parseQueryString(it, configuration.arrayMode) } ?: emptyList())
        return decodeUrlParams(UrlParamsDecoder(serializersModule, params, configuration.ignoreUnknownKeys), deserializer)
    }

    override fun <T> encodeToString(serializer: SerializationStrategy<T>, value: T): String =
        encodeToUrl(serializer, value)

    override fun <T> decodeFromString(deserializer: DeserializationStrategy<T>, string: String): T =
        decodeFromUrl(deserializer, string)
}

/** Creates a [UrlFormat] for the given path [template]. */
public fun UrlFormat(
    template: String,
    builderAction: UrlFormatBuilder.() -> Unit = {},
): UrlFormat {
    val builder = UrlFormatBuilder()
    builder.builderAction()
    return UrlFormat(
        template = template,
        configuration = builder.buildConfiguration(),
        baseUrl = builder.baseUrl,
        serializersModule = builder.serializersModule,
    )
}

/** Mutable settings for building a [UrlFormat] instance. */
public class UrlFormatBuilder internal constructor() {
    /** Encode query properties equal to their default value. `false` by default. */
    public var encodeDefaults: Boolean = false

    /** Ignore query keys that do not map to any property. `false` by default. */
    public var ignoreUnknownKeys: Boolean = false

    /** Collection representation in the query string, see [ArrayMode]. */
    public var arrayMode: ArrayMode = ArrayMode.Repeat

    /**
     * When set, encoded URLs are prefixed with this base, for example
     * `https://api.github.com`. A trailing slash is trimmed before the
     * template path is appended. Decoding is not affected.
     */
    public var baseUrl: String? = null

    /** Module with contextual and polymorphic serializers. */
    public var serializersModule: SerializersModule = EmptySerializersModule()

    internal fun buildConfiguration(): UrlQueryConfiguration =
        UrlQueryConfiguration(encodeDefaults, ignoreUnknownKeys, arrayMode)
}

internal class UrlParts(
    val scheme: String?,
    val authority: String?,
    val path: String,
    val query: String?,
    val fragment: String?,
)

// RFC 3986 appendix B reference regex, with non-capturing groups. This is a
// component splitter only — no validation or normalization happens here.
private val URL_PATTERN =
    Regex("^(?:([^:/?#]+):)?(?://([^/?#]*))?([^?#]*)(?:\\?([^#]*))?(?:#(.*))?$")

internal fun splitUrl(url: String): UrlParts {
    val match = URL_PATTERN.matchEntire(url)
        ?: throw UrlSerializationException("Malformed URL: '$url'")
    return UrlParts(
        scheme = match.groups[1]?.value,
        authority = match.groups[2]?.value,
        path = match.groups[3]?.value.orEmpty(),
        query = match.groups[4]?.value,
        fragment = match.groups[5]?.value,
    )
}

/** Encodes [value] to a URL string using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.encodeToUrl(value: T): String =
    encodeToUrl(serializersModule.serializer(), value)

/** Decodes [url] using a serializer retrieved from the module. */
public inline fun <reified T> UrlFormat.decodeFromUrl(url: String): T =
    decodeFromUrl(serializersModule.serializer(), url)
