package io.github.cometkim.kourl

import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

class W3cUrlInteropTest {

    @Serializable
    data class RepoIssues(
        val owner: String,
        val repo: String,
        val page: Int = 1,
    )

    private val format = UrlFormat("/repos/{owner}/{repo}/issues")

    @Test
    fun decodeFromUrl() {
        val url = URL("https://api.github.com/repos/cometkim/kourl/issues?page=2")
        assertEquals(RepoIssues("cometkim", "kourl", page = 2), format.decodeFromUrl(url))
    }

    @Test
    fun decodeQueryFromUrl() {
        val url = URL("https://example.com/anything?owner=a&repo=b&page=3")
        assertEquals(RepoIssues("a", "b", page = 3), UrlQuery.decodeFromUrl(url))
    }

    @Test
    fun urlConstructorWithBase() {
        val url = URL("/repos/cometkim/kourl/issues?page=2", "https://api.github.com")
        assertEquals(RepoIssues("cometkim", "kourl", page = 2), format.decodeFromUrl(url))
    }

    @Test
    fun encodeToW3cUrl() {
        val github = UrlFormat("/repos/{owner}/{repo}/issues") {
            baseUrl = "https://api.github.com"
        }
        val url = github.encodeToW3cUrl(RepoIssues("cometkim", "kourl", page = 2))
        assertEquals("https://api.github.com/repos/cometkim/kourl/issues?page=2", url.href)
    }

    @Serializable
    data class TagPath(val name: String)

    @Test
    fun rawEncodingSurvivesUrlRoundTrip() {
        val path = UrlPath("/tags/{name}")
        val url = URL("https://example.com/tags/c%2B%2B%2Fstl")
        assertEquals(TagPath("c++/stl"), path.decodeFromUrl(url))
    }
}
