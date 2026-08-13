package io.github.cometkim.kourl

import kotlinx.serialization.Serializable
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaUriInteropTest {

    @Serializable
    data class RepoIssues(
        val owner: String,
        val repo: String,
        val page: Int = 1,
    )

    @Serializable
    data class TagPath(val name: String)

    private val format = UrlFormat("/repos/{owner}/{repo}/issues")

    @Test
    fun decodeFromUri() {
        val uri = URI("https://api.github.com/repos/cometkim/kourl/issues?page=2")
        assertEquals(RepoIssues("cometkim", "kourl", page = 2), format.decodeFromUri(uri))
    }

    @Test
    fun decodeQueryFromUri() {
        val uri = URI("https://example.com/anything?owner=a&repo=b&page=3")
        assertEquals(RepoIssues("a", "b", page = 3), UrlQuery.decodeFromUri(uri))
    }

    @Test
    fun encodeToUri() {
        val github = UrlFormat("/repos/{owner}/{repo}/issues") {
            baseUrl = "https://api.github.com"
        }
        val uri = github.encodeToUri(RepoIssues("cometkim", "kourl", page = 2))
        assertEquals(URI("https://api.github.com/repos/cometkim/kourl/issues?page=2"), uri)
        assertEquals("api.github.com", uri.host)
    }

    @Test
    fun rawEncodingSurvivesUriRoundTrip() {
        val path = UrlPath("/tags/{name}")
        val uri = URI("https://example.com/tags/c%2B%2B%2Fstl")
        assertEquals(TagPath("c++/stl"), path.decodeFromUri(uri))
    }
}
