package io.github.cometkim.kourl

/**
 * How collection properties are represented in a query string.
 */
public enum class ArrayMode {
    /** `tag=a&tag=b` — the key is repeated per item. This is the default. */
    Repeat,

    /** `tag[]=a&tag[]=b` — PHP/Rails style bracket suffix. */
    Brackets,

    /**
     * `tag=a,b` — a single key with comma-joined items.
     *
     * Items are percent-encoded individually before joining, so an item that
     * itself contains a comma round-trips as `%2C`.
     */
    CommaSeparated,
}
