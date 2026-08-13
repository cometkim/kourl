package io.github.cometkim.kourl

/** A single query parameter occurrence with fully decoded values. */
internal class QueryParam(
    val key: String,
    /** The whole decoded value, used when the target property is a scalar. */
    val value: String,
    /** The decoded item values, used when the target property is a collection. */
    val listValues: List<String>,
)

/**
 * Parses a raw (still percent-encoded) query string into parameters.
 *
 * A leading `?` is tolerated, `+` decodes to a space, a `[]` suffix on keys is
 * stripped, and a key without `=` decodes to an empty value. Comma splitting
 * for [ArrayMode.CommaSeparated] happens before percent-decoding, so encoded
 * commas (`%2C`) survive inside items.
 */
internal fun parseQueryString(query: String, arrayMode: ArrayMode): List<QueryParam> {
    val trimmed = query.removePrefix("?")
    if (trimmed.isEmpty()) return emptyList()
    return trimmed.split('&').filter { it.isNotEmpty() }.map { part ->
        val eq = part.indexOf('=')
        val rawKey = if (eq >= 0) part.take(eq) else part
        val rawValue = if (eq >= 0) part.substring(eq + 1) else ""
        val key = UrlCodec.decode(rawKey, plusAsSpace = true).removeSuffix("[]")
        val value = UrlCodec.decode(rawValue, plusAsSpace = true)
        val listValues = if (arrayMode == ArrayMode.CommaSeparated) {
            rawValue.split(',').map { UrlCodec.decode(it, plusAsSpace = true) }
        } else {
            listOf(value)
        }
        QueryParam(key, value, listValues)
    }
}

/** Builds a [QueryParam] from an already-decoded key/value pair. */
internal fun decodedQueryParam(key: String, value: String, arrayMode: ArrayMode): QueryParam {
    val normalizedKey = key.removeSuffix("[]")
    val listValues = if (arrayMode == ArrayMode.CommaSeparated) value.split(',') else listOf(value)
    return QueryParam(normalizedKey, value, listValues)
}

/** A property captured by [UrlFieldsEncoder]; values are plain, not yet percent-encoded. */
internal class EncodedField(
    val key: String,
    val values: List<String>,
    val isList: Boolean,
)

internal fun renderQueryString(fields: List<EncodedField>, arrayMode: ArrayMode): String = buildString {
    fun appendPair(encodedKey: String, encodedValue: String) {
        if (isNotEmpty()) append('&')
        append(encodedKey)
        append('=')
        append(encodedValue)
    }
    for (field in fields) {
        val key = UrlCodec.encode(field.key)
        if (!field.isList) {
            appendPair(key, UrlCodec.encode(field.values.single()))
        } else when (arrayMode) {
            ArrayMode.Repeat -> field.values.forEach { appendPair(key, UrlCodec.encode(it)) }
            ArrayMode.Brackets -> field.values.forEach { appendPair("$key[]", UrlCodec.encode(it)) }
            ArrayMode.CommaSeparated -> {
                if (field.values.isNotEmpty()) {
                    appendPair(key, field.values.joinToString(",") { UrlCodec.encode(it) })
                }
            }
        }
    }
}

internal fun fieldsToPairs(fields: List<EncodedField>, arrayMode: ArrayMode): List<Pair<String, String>> = buildList {
    for (field in fields) {
        if (!field.isList) {
            add(field.key to field.values.single())
        } else when (arrayMode) {
            ArrayMode.Repeat -> field.values.forEach { add(field.key to it) }
            ArrayMode.Brackets -> field.values.forEach { add("${field.key}[]" to it) }
            ArrayMode.CommaSeparated -> {
                if (field.values.isNotEmpty()) {
                    add(field.key to field.values.joinToString(","))
                }
            }
        }
    }
}
