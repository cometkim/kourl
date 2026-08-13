package io.github.cometkim.kourl

import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.AbstractDecoder
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.modules.SerializersModule

/** Shared string-token to primitive conversions for URL decoding. */
internal abstract class UrlTokenDecoder : AbstractDecoder() {

    /** Consumes and returns the next string token. */
    protected abstract fun token(): String

    /** The key or property name the current token belongs to, for error messages. */
    protected abstract fun tokenName(): String

    protected fun typeError(expected: String, actual: String): Nothing =
        throw UrlSerializationException("Expected $expected for '${tokenName()}' but got '$actual'")

    override fun decodeString(): String = token()

    override fun decodeBoolean(): Boolean {
        val token = token()
        return when (token.lowercase()) {
            "true", "1" -> true
            "false", "0" -> false
            else -> typeError("Boolean", token)
        }
    }

    override fun decodeByte(): Byte = token().let { it.toByteOrNull() ?: typeError("Byte", it) }
    override fun decodeShort(): Short = token().let { it.toShortOrNull() ?: typeError("Short", it) }
    override fun decodeInt(): Int = token().let { it.toIntOrNull() ?: typeError("Int", it) }
    override fun decodeLong(): Long = token().let { it.toLongOrNull() ?: typeError("Long", it) }
    override fun decodeFloat(): Float = token().let { it.toFloatOrNull() ?: typeError("Float", it) }
    override fun decodeDouble(): Double = token().let { it.toDoubleOrNull() ?: typeError("Double", it) }

    override fun decodeChar(): Char = token().let { it.singleOrNull() ?: typeError("Char", it) }

    override fun decodeEnum(enumDescriptor: SerialDescriptor): Int {
        val token = token()
        val index = enumDescriptor.getElementIndex(token)
        if (index == CompositeDecoder.UNKNOWN_NAME) {
            val allowed = (0 until enumDescriptor.elementsCount).map(enumDescriptor::getElementName)
            throw UrlSerializationException(
                "'$token' is not a valid value for '${tokenName()}'; expected one of $allowed",
            )
        }
        return index
    }
}

/**
 * Decodes a `@Serializable` class from parsed [QueryParam]s.
 *
 * Missing optional properties fall back to their defaults, missing nullable
 * properties decode to null, and missing required properties surface as a
 * [kotlinx.serialization.MissingFieldException] (wrapped by the calling
 * format). Unknown keys are rejected unless [ignoreUnknownKeys] is set.
 */
internal class UrlParamsDecoder(
    override val serializersModule: SerializersModule,
    private val params: List<QueryParam>,
    private val ignoreUnknownKeys: Boolean,
) : UrlTokenDecoder() {

    private var begun = false
    private var elementIndex = 0
    private var currentKey = ""
    private var currentParams: List<QueryParam> = emptyList()

    override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder {
        if (!begun) {
            if (descriptor.kind != StructureKind.CLASS && descriptor.kind != StructureKind.OBJECT) {
                throw UrlSerializationException(
                    "Only classes can be decoded from a URL at the top level, but was: ${descriptor.kind}",
                )
            }
            begun = true
            if (!ignoreUnknownKeys) validateKeys(descriptor)
            return this
        }
        if (descriptor.kind == StructureKind.LIST) {
            return ListParamDecoder(currentKey, currentParams.flatMap { it.listValues })
        }
        throw UrlSerializationException(
            "Nested ${descriptor.kind} structures are not supported in a URL (property '$currentKey')",
        )
    }

    private fun validateKeys(descriptor: SerialDescriptor) {
        for (param in params) {
            if (descriptor.getElementIndex(param.key) == CompositeDecoder.UNKNOWN_NAME) {
                throw UrlSerializationException(
                    "Unknown key '${param.key}' for '${descriptor.serialName}'. " +
                        "Enable 'ignoreUnknownKeys' to ignore unknown keys",
                )
            }
        }
    }

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int {
        while (elementIndex < descriptor.elementsCount) {
            val index = elementIndex++
            val name = descriptor.getElementName(index)
            val matches = params.filter { it.key == name }
            if (matches.isEmpty()) {
                // Present in the class but absent from the URL:
                // optional -> use the default; nullable -> decode null;
                // otherwise skip and let the deserializer report the missing field.
                if (descriptor.isElementOptional(index)) continue
                if (descriptor.getElementDescriptor(index).isNullable) {
                    currentKey = name
                    currentParams = emptyList()
                    return index
                }
                continue
            }
            currentKey = name
            currentParams = matches
            return index
        }
        return CompositeDecoder.DECODE_DONE
    }

    override fun decodeNotNullMark(): Boolean = currentParams.isNotEmpty()

    override fun token(): String =
        currentParams.firstOrNull()?.value
            ?: throw UrlSerializationException("Missing value for '$currentKey'")

    override fun tokenName(): String = currentKey

    private inner class ListParamDecoder(
        private val key: String,
        private val items: List<String>,
    ) : UrlTokenDecoder() {
        override val serializersModule: SerializersModule
            get() = this@UrlParamsDecoder.serializersModule

        private var position = 0

        override fun decodeElementIndex(descriptor: SerialDescriptor): Int =
            if (position < items.size) position else CompositeDecoder.DECODE_DONE

        override fun token(): String = items[position++]

        override fun tokenName(): String = key

        override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder {
            throw UrlSerializationException(
                "Nested ${descriptor.kind} structures are not supported inside collection '$key'",
            )
        }
    }
}
