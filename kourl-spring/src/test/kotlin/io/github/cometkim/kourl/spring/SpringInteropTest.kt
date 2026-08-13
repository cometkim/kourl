package io.github.cometkim.kourl.spring

import io.github.cometkim.kourl.UrlFormat
import io.github.cometkim.kourl.UrlQuery
import kotlinx.serialization.Serializable
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.util.UriComponentsBuilder
import kotlin.test.Test
import kotlin.test.assertEquals

class SpringInteropTest {

    @Serializable
    data class Search(
        val q: String,
        val page: Int = 1,
        val tags: List<String> = emptyList(),
    )

    @Serializable
    data class RepoIssues(
        val owner: String,
        val repo: String,
        val page: Int = 1,
    )

    @Test
    fun decodeFromQueryParams() {
        val params = LinkedMultiValueMap<String, String>().apply {
            add("q", "kotlin url")
            add("page", "2")
            add("tags", "web")
            add("tags", "serialization")
        }
        assertEquals(
            Search("kotlin url", 2, listOf("web", "serialization")),
            UrlQuery.decodeFromQueryParams(params),
        )
    }

    @Test
    fun encodeToQueryParams() {
        val params = UrlQuery.encodeToQueryParams(Search("kotlin url", 2, listOf("web", "serialization")))
        assertEquals(listOf("kotlin url"), params["q"])
        assertEquals(listOf("2"), params["page"])
        assertEquals(listOf("web", "serialization"), params["tags"])
    }

    @Test
    fun encodeToUriComponents() {
        val format = UrlFormat("/repos/{owner}/{repo}/issues") {
            baseUrl = "https://api.github.com"
        }
        val components = format.encodeToUriComponents(RepoIssues("cometkim", "kourl", page = 2))
        assertEquals("https://api.github.com/repos/cometkim/kourl/issues?page=2", components.toUriString())
        assertEquals("api.github.com", components.host)
    }

    @Test
    fun decodeFromUriComponents() {
        val format = UrlFormat("/repos/{owner}/{repo}/issues")
        val components = UriComponentsBuilder
            .fromUriString("https://api.github.com/repos/cometkim/kourl/issues?page=2")
            .build(true)
        assertEquals(RepoIssues("cometkim", "kourl", page = 2), format.decodeFromUriComponents(components))
    }

    @Test
    fun uriComponentsRoundTripWithEscapedValues() {
        val format = UrlFormat("/search")
        val components = format.encodeToUriComponents(Search(q = "hello world & more"))
        assertEquals("/search?q=hello%20world%20%26%20more", components.toUriString())
        assertEquals(Search("hello world & more"), format.decodeFromUriComponents(components))
    }
}
