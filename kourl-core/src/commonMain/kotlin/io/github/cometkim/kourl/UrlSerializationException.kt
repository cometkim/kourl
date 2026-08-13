package io.github.cometkim.kourl

import kotlinx.serialization.SerializationException

/**
 * Thrown when URL encoding or decoding fails: malformed percent-encoding,
 * a path that does not match its template, an unknown query key in strict mode,
 * a missing required property, or a value that cannot be converted to the
 * target property type.
 *
 * Extends [SerializationException], so generic kotlinx.serialization error
 * handling keeps working.
 */
public class UrlSerializationException(
    message: String,
    cause: Throwable? = null,
) : SerializationException(message, cause)
