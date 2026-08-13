package io.github.cometkim.kourl

/**
 * Minimal, dependency-free percent-encoding codec (RFC 3986).
 *
 * Encoding keeps only the unreserved set (`A-Z a-z 0-9 - . _ ~`) and
 * percent-encodes everything else as UTF-8 bytes with uppercase hex digits.
 * This is the strictest form, accepted in both path and query components,
 * and it keeps encoded output identical across all targets — the reason this
 * exists instead of delegating to per-platform encoders, which disagree with
 * each other (`URLEncoder` emits `+` for spaces, `encodeURIComponent` leaves
 * `!'()*` bare, native and wasmWasi have none).
 *
 * This codec is deliberately the whole extent of kourl's own URL handling:
 * escaping and unescaping of single, already-isolated components. Anything
 * that requires real parsing or normalization — authority, IDN, WHATWG
 * quirks — belongs to the platform URL types consumed via the adapters, and
 * must not grow here.
 */
internal object UrlCodec {

    private const val HEX_DIGITS = "0123456789ABCDEF"

    private fun isUnreserved(byte: Byte): Boolean {
        val c = byte.toInt().toChar()
        return c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' ||
            c == '-' || c == '.' || c == '_' || c == '~'
    }

    fun encode(value: String): String {
        val bytes = value.encodeToByteArray()
        if (bytes.all(::isUnreserved)) return value
        return buildString(bytes.size + 8) {
            for (byte in bytes) {
                if (isUnreserved(byte)) {
                    append(byte.toInt().toChar())
                } else {
                    val i = byte.toInt() and 0xFF
                    append('%')
                    append(HEX_DIGITS[i shr 4])
                    append(HEX_DIGITS[i and 0x0F])
                }
            }
        }
    }

    /**
     * Decodes percent-escapes. When [plusAsSpace] is set, `+` decodes to a
     * space (query component semantics); otherwise `+` is kept literally
     * (path component semantics).
     */
    fun decode(value: String, plusAsSpace: Boolean): String {
        if (value.none { it == '%' || (plusAsSpace && it == '+') }) return value

        var bytes = ByteArray(value.length)
        var size = 0
        fun push(byte: Byte) {
            if (size == bytes.size) bytes = bytes.copyOf(bytes.size * 2)
            bytes[size++] = byte
        }

        var i = 0
        while (i < value.length) {
            val c = value[i]
            when {
                c == '%' -> {
                    if (i + 2 >= value.length) {
                        throw UrlSerializationException(
                            "Incomplete percent-encoding at index $i in '$value'",
                        )
                    }
                    val hi = hexDigit(value, i + 1)
                    val lo = hexDigit(value, i + 2)
                    push(((hi shl 4) or lo).toByte())
                    i += 3
                }
                c == '+' && plusAsSpace -> {
                    push(' '.code.toByte())
                    i++
                }
                c.code < 0x80 -> {
                    push(c.code.toByte())
                    i++
                }
                else -> {
                    // Raw (already decoded) non-ASCII character in the input;
                    // append its UTF-8 bytes as-is, keeping surrogate pairs together.
                    val end = if (c.isHighSurrogate() && i + 1 < value.length) i + 2 else i + 1
                    for (byte in value.substring(i, end).encodeToByteArray()) {
                        push(byte)
                    }
                    i = end
                }
            }
        }
        return bytes.decodeToString(0, size)
    }

    private fun hexDigit(value: String, index: Int): Int =
        when (val c = value[index]) {
            in '0'..'9' -> c - '0'
            in 'a'..'f' -> c - 'a' + 10
            in 'A'..'F' -> c - 'A' + 10
            else -> throw UrlSerializationException(
                "Invalid percent-encoding at index ${index - 1} in '$value'",
            )
        }
}
