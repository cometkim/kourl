package io.github.cometkim.kourl

import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.AbstractEncoder
import kotlinx.serialization.encoding.CompositeEncoder
import kotlinx.serialization.modules.SerializersModule

/**
 * Encodes a `@Serializable` class into a flat list of [EncodedField]s.
 *
 * Supported shapes: a top-level class (or object) whose properties are
 * primitives, enums, inline value classes, nullables of those, and lists of
 * those. Null values are omitted. Nested classes and maps are rejected with a
 * descriptive error.
 *
 * @param forceKeys property names that must be emitted even when they equal
 *   their default value — used for path template variables, which cannot be
 *   omitted from a rendered path.
 */
internal class UrlFieldsEncoder(
    override val serializersModule: SerializersModule,
    private val encodeDefaults: Boolean,
    private val forceKeys: Set<String> = emptySet(),
) : AbstractEncoder() {

    val fields: MutableList<EncodedField> = mutableListOf()

    private var begun = false
    private var currentKey: String? = null

    override fun shouldEncodeElementDefault(descriptor: SerialDescriptor, index: Int): Boolean =
        encodeDefaults || descriptor.getElementName(index) in forceKeys

    override fun encodeElement(descriptor: SerialDescriptor, index: Int): Boolean {
        currentKey = descriptor.getElementName(index)
        return true
    }

    override fun encodeValue(value: Any) {
        addScalar(value.toString())
    }

    override fun encodeString(value: String) {
        addScalar(value)
    }

    override fun encodeEnum(enumDescriptor: SerialDescriptor, index: Int) {
        addScalar(enumDescriptor.getElementName(index))
    }

    override fun encodeNull() {
        // Null properties are omitted from the URL entirely.
        currentKey = null
    }

    private fun addScalar(value: String) {
        val key = currentKey ?: throw UrlSerializationException(
            "Only classes with named properties can be encoded to a URL; got a top-level primitive value",
        )
        fields.add(EncodedField(key, listOf(value), isList = false))
        currentKey = null
    }

    override fun beginStructure(descriptor: SerialDescriptor): CompositeEncoder {
        if (!begun) {
            if (descriptor.kind != StructureKind.CLASS && descriptor.kind != StructureKind.OBJECT) {
                throw UrlSerializationException(
                    "Only classes can be encoded to a URL at the top level, but was: ${descriptor.kind}",
                )
            }
            begun = true
            return this
        }
        val key = currentKey
        if (descriptor.kind == StructureKind.LIST && key != null) {
            currentKey = null
            return ListFieldEncoder(key)
        }
        throw UrlSerializationException(
            "Nested ${descriptor.kind} structures are not supported in a URL" +
                (key?.let { " (property '$it')" } ?: ""),
        )
    }

    private inner class ListFieldEncoder(private val key: String) : AbstractEncoder() {
        override val serializersModule: SerializersModule
            get() = this@UrlFieldsEncoder.serializersModule

        private val items = mutableListOf<String>()

        override fun encodeValue(value: Any) {
            items.add(value.toString())
        }

        override fun encodeString(value: String) {
            items.add(value)
        }

        override fun encodeEnum(enumDescriptor: SerialDescriptor, index: Int) {
            items.add(enumDescriptor.getElementName(index))
        }

        override fun encodeNull() {
            throw UrlSerializationException("Null items in collection '$key' cannot be represented in a URL")
        }

        override fun beginStructure(descriptor: SerialDescriptor): CompositeEncoder {
            throw UrlSerializationException(
                "Nested ${descriptor.kind} structures are not supported inside collection '$key'",
            )
        }

        override fun endStructure(descriptor: SerialDescriptor) {
            this@UrlFieldsEncoder.fields.add(EncodedField(key, items.toList(), isList = true))
        }
    }
}
