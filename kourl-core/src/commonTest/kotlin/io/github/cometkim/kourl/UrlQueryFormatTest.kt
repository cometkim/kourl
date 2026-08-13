package io.github.cometkim.kourl

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class UrlQueryFormatTest {

    @Serializable
    data class SearchQuery(
        val q: String,
        val page: Int = 1,
        val size: Int = 20,
    )

    @Test
    fun encodeSimple() {
        val query = UrlQuery.encodeToString(SearchQuery(q = "kotlin", page = 2, size = 50))
        assertEquals("q=kotlin&page=2&size=50", query)
    }

    @Test
    fun decodeSimple() {
        val decoded = UrlQuery.decodeFromString<SearchQuery>("q=kotlin&page=2&size=50")
        assertEquals(SearchQuery(q = "kotlin", page = 2, size = 50), decoded)
    }

    @Test
    fun decodeUsesDefaults() {
        val decoded = UrlQuery.decodeFromString<SearchQuery>("q=kotlin")
        assertEquals(SearchQuery(q = "kotlin", page = 1, size = 20), decoded)
    }

    @Test
    fun defaultFormatOmitsDefaults() {
        val query = UrlQuery.encodeToString(SearchQuery(q = "kotlin"))
        assertEquals("q=kotlin", query)
    }

    @Test
    fun encodeDefaultsWhenConfigured() {
        val format = UrlQuery { encodeDefaults = true }
        val query = format.encodeToString(SearchQuery(q = "kotlin"))
        assertEquals("q=kotlin&page=1&size=20", query)
    }

    @Serializable
    data class Optionals(
        val a: String? = null,
        val b: Int? = null,
    )

    @Test
    fun nullValuesAreOmitted() {
        assertEquals("a=x", UrlQuery.encodeToString(Optionals(a = "x")))
        assertEquals(Optionals(a = "x"), UrlQuery.decodeFromString<Optionals>("a=x"))
        assertNull(UrlQuery.decodeFromString<Optionals>("a=x").b)
    }

    @Serializable
    data class Multi(val tag: List<String>, val n: Int = 0)

    @Test
    fun repeatedKeyList() {
        val value = Multi(tag = listOf("a", "b", "c"), n = 1)
        val encoded = UrlQuery.encodeToString(value)
        assertEquals("tag=a&tag=b&tag=c&n=1", encoded)
        assertEquals(value, UrlQuery.decodeFromString<Multi>(encoded))
    }

    @Test
    fun bracketArrayMode() {
        val format = UrlQuery { arrayMode = ArrayMode.Brackets }
        val value = Multi(tag = listOf("a", "b"), n = 1)
        val encoded = format.encodeToString(value)
        assertEquals("tag[]=a&tag[]=b&n=1", encoded)
        assertEquals(value, format.decodeFromString<Multi>(encoded))
    }

    @Test
    fun commaArrayMode() {
        val format = UrlQuery { arrayMode = ArrayMode.CommaSeparated }
        val value = Multi(tag = listOf("a", "b"), n = 1)
        val encoded = format.encodeToString(value)
        assertEquals("tag=a,b&n=1", encoded)
        assertEquals(value, format.decodeFromString<Multi>(encoded))
    }

    @Serializable
    enum class Sort {
        @SerialName("relevance") Relevance,
        @SerialName("date") Date,
    }

    @Serializable
    data class WithEnum(val sort: Sort = Sort.Relevance, val q: String)

    @Test
    fun enumUsesSerialName() {
        val encoded = UrlQuery.encodeToString(WithEnum(sort = Sort.Date, q = "x"))
        assertEquals("sort=date&q=x", encoded)
        assertEquals(WithEnum(Sort.Date, "x"), UrlQuery.decodeFromString<WithEnum>(encoded))
    }

    @Serializable
    data class Escaped(val q: String)

    @Test
    fun valuesArePercentEncoded() {
        val encoded = UrlQuery.encodeToString(Escaped(q = "hello world & more=stuff"))
        assertEquals("q=hello%20world%20%26%20more%3Dstuff", encoded)
        assertEquals(Escaped("hello world & more=stuff"), UrlQuery.decodeFromString<Escaped>(encoded))
    }

    @Test
    fun decodePlusAsSpace() {
        assertEquals(Escaped("hello world"), UrlQuery.decodeFromString<Escaped>("q=hello+world"))
    }

    @Test
    fun decodeUnicode() {
        val value = Escaped(q = "한글 검색어")
        val encoded = UrlQuery.encodeToString(value)
        assertEquals(value, UrlQuery.decodeFromString<Escaped>(encoded))
    }

    @Serializable
    data class Strict(val a: String)

    @Test
    fun unknownKeysRejectedByDefault() {
        assertFailsWith<UrlSerializationException> {
            UrlQuery.decodeFromString<Strict>("a=1&unknown=2")
        }
    }

    @Test
    fun unknownKeysIgnoredWhenConfigured() {
        val format = UrlQuery { ignoreUnknownKeys = true }
        assertEquals(Strict("1"), format.decodeFromString<Strict>("a=1&unknown=2"))
    }

    @Test
    fun missingRequiredFieldFails() {
        assertFailsWith<UrlSerializationException> {
            UrlQuery.decodeFromString<Strict>("b=1")
        }
    }

    @Serializable
    data class Flags(val on: Boolean = false, val off: Boolean = true)

    @Test
    fun booleans() {
        val encoded = UrlQuery.encodeToString(Flags(on = true, off = false))
        assertEquals("on=true&off=false", encoded)
        assertEquals(Flags(on = true, off = false), UrlQuery.decodeFromString<Flags>(encoded))
    }

    @Test
    fun emptyValueDecodesAsEmptyString() {
        assertEquals(Escaped(""), UrlQuery.decodeFromString<Escaped>("q="))
        assertEquals(Escaped(""), UrlQuery.decodeFromString<Escaped>("q"))
    }
}
