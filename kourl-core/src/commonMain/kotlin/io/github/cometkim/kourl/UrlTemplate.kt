package io.github.cometkim.kourl

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.modules.SerializersModule

internal sealed class TemplateSegment {
    class Literal(val value: String) : TemplateSegment()
    class Variable(val name: String) : TemplateSegment()
}

/**
 * A parsed path template such as `/repos/{owner}/{repo}`.
 *
 * Variables must span a whole segment. Template validity is a programming
 * error, so violations throw [IllegalArgumentException] at construction time
 * rather than [UrlSerializationException].
 */
internal class UrlTemplate(val template: String) {
    private val leadingSlash: Boolean = template.startsWith("/")
    val segments: List<TemplateSegment>
    val variables: Set<String>

    init {
        val parts = template.split('/').filter { it.isNotEmpty() }
        require(parts.isNotEmpty()) { "Path template must not be empty" }
        val names = LinkedHashSet<String>()
        segments = parts.map { part ->
            if (part.startsWith("{") && part.endsWith("}")) {
                val name = part.substring(1, part.length - 1)
                require(name.isNotEmpty()) { "Empty variable name in path template '$template'" }
                require('{' !in name && '}' !in name) { "Invalid variable '$part' in path template '$template'" }
                require(names.add(name)) { "Duplicate variable '{$name}' in path template '$template'" }
                TemplateSegment.Variable(name)
            } else {
                require('{' !in part && '}' !in part) {
                    "Invalid segment '$part' in path template '$template'; " +
                        "a variable must span a whole segment, like '{name}'"
                }
                TemplateSegment.Literal(part)
            }
        }
        variables = names
    }

    /** Renders the path. [encodedValue] must return an already percent-encoded value. */
    fun render(encodedValue: (String) -> String): String = buildString {
        for (segment in segments) {
            if (isNotEmpty() || leadingSlash) append('/')
            when (segment) {
                is TemplateSegment.Literal -> append(segment.value)
                is TemplateSegment.Variable -> append(encodedValue(segment.name))
            }
        }
    }

    /**
     * Matches [path] against this template. Returns raw (still encoded)
     * variable values in template order, or null when the path does not match.
     * Leading and trailing slashes are tolerated on either side.
     */
    fun match(path: String): List<Pair<String, String>>? {
        val parts = path.split('/').toMutableList()
        if (parts.isNotEmpty() && parts.first().isEmpty()) parts.removeAt(0)
        if (parts.isNotEmpty() && parts.last().isEmpty()) parts.removeAt(parts.size - 1)
        if (parts.size != segments.size) return null

        val values = mutableListOf<Pair<String, String>>()
        for ((index, segment) in segments.withIndex()) {
            val part = parts[index]
            when (segment) {
                is TemplateSegment.Literal ->
                    if (UrlCodec.decode(part, plusAsSpace = false) != segment.value) return null
                is TemplateSegment.Variable -> values.add(segment.name to part)
            }
        }
        return values
    }
}

/** Fields of a value split into path variables (percent-encoded) and query fields. */
internal class SplitFields(
    val path: Map<String, String>,
    val query: List<EncodedField>,
)

internal fun <T> encodeSplitFields(
    serializer: SerializationStrategy<T>,
    value: T,
    template: UrlTemplate,
    serializersModule: SerializersModule,
    encodeDefaults: Boolean,
): SplitFields {
    val encoder = UrlFieldsEncoder(serializersModule, encodeDefaults, forceKeys = template.variables)
    encoder.encodeSerializableValue(serializer, value)

    val pathValues = mutableMapOf<String, String>()
    val queryFields = mutableListOf<EncodedField>()
    for (field in encoder.fields) {
        if (field.key in template.variables) {
            if (field.isList) {
                throw UrlSerializationException(
                    "Collection property '${field.key}' cannot be used as path variable '{${field.key}}'",
                )
            }
            pathValues[field.key] = UrlCodec.encode(field.values.single())
        } else {
            queryFields.add(field)
        }
    }

    val missing = template.variables.filter { it !in pathValues }
    if (missing.isNotEmpty()) {
        throw UrlSerializationException(
            "Missing values for path variables ${missing.map { "{$it}" }} of template " +
                "'${template.template}'; path variables cannot be null",
        )
    }
    return SplitFields(pathValues, queryFields)
}

/** Builds a [QueryParam] from a raw path segment (no `+`-as-space in paths). */
internal fun pathParam(name: String, rawValue: String): QueryParam {
    val decoded = UrlCodec.decode(rawValue, plusAsSpace = false)
    return QueryParam(name, decoded, listOf(decoded))
}

/** Runs [deserializer], normalizing any serialization failure to [UrlSerializationException]. */
internal fun <T> decodeUrlParams(decoder: UrlParamsDecoder, deserializer: DeserializationStrategy<T>): T =
    try {
        decoder.decodeSerializableValue(deserializer)
    } catch (e: UrlSerializationException) {
        throw e
    } catch (e: SerializationException) {
        throw UrlSerializationException(e.message ?: "Failed to decode URL payload", e)
    }
