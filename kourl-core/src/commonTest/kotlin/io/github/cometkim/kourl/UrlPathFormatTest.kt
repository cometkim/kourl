package io.github.cometkim.kourl

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UrlPathFormatTest {

    @Serializable
    data class UserRepo(val owner: String, val repo: String)

    @Test
    fun encodePath() {
        val format = UrlPath("/repos/{owner}/{repo}")
        val path = format.encodeToPath(UserRepo(owner = "cometkim", repo = "kourl"))
        assertEquals("/repos/cometkim/kourl", path)
    }

    @Test
    fun decodePath() {
        val format = UrlPath("/repos/{owner}/{repo}")
        val decoded = format.decodeFromPath<UserRepo>("/repos/cometkim/kourl")
        assertEquals(UserRepo("cometkim", "kourl"), decoded)
    }

    @Serializable
    data class Tag(val name: String)

    @Test
    fun pathSegmentsArePercentEncoded() {
        val format = UrlPath("/tags/{name}")
        assertEquals("/tags/c%2B%2B%2Fstl", format.encodeToPath(Tag("c++/stl")))
        assertEquals(Tag("c++/stl"), format.decodeFromPath<Tag>("/tags/c%2B%2B%2Fstl"))
    }

    @Test
    fun mismatchedPathFails() {
        val format = UrlPath("/repos/{owner}/{repo}")
        assertFailsWith<UrlSerializationException> {
            format.decodeFromPath<UserRepo>("/users/cometkim")
        }
    }

    @Test
    fun literalSegmentsMustMatch() {
        val format = UrlPath("/repos/{owner}/{repo}")
        assertFailsWith<UrlSerializationException> {
            format.decodeFromPath<UserRepo>("/projects/cometkim/kourl")
        }
    }

    @Serializable
    data class Typed(val id: Long, val active: Boolean)

    @Test
    fun typedSegments() {
        val format = UrlPath("/items/{id}/{active}")
        assertEquals("/items/42/true", format.encodeToPath(Typed(42L, true)))
        assertEquals(Typed(42L, true), format.decodeFromPath<Typed>("/items/42/true"))
    }

    @Serializable
    enum class Section {
        @SerialName("issues") Issues,
        @SerialName("pulls") Pulls,
    }

    @Serializable
    data class RepoSection(val owner: String, val repo: String, val section: Section)

    @Test
    fun enumSegment() {
        val format = UrlPath("/repos/{owner}/{repo}/{section}")
        val value = RepoSection("cometkim", "kourl", Section.Pulls)
        assertEquals("/repos/cometkim/kourl/pulls", format.encodeToPath(value))
        assertEquals(value, format.decodeFromPath<RepoSection>("/repos/cometkim/kourl/pulls"))
    }
}
