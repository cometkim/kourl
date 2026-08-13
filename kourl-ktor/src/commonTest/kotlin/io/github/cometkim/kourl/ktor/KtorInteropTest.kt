package io.github.cometkim.kourl.ktor

import io.github.cometkim.kourl.UrlFormat
import io.github.cometkim.kourl.UrlQuery
import io.ktor.http.Url
import io.ktor.http.parametersOf
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorInteropTest {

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
    fun decodeFromParameters() {
        val parameters = parametersOf(
            "q" to listOf("kotlin url"),
            "page" to listOf("2"),
            "tags" to listOf("web", "serialization"),
        )
        assertEquals(
            Search("kotlin url", 2, listOf("web", "serialization")),
            UrlQuery.decodeFromParameters(parameters),
        )
    }

    @Test
    fun encodeToParameters() {
        val parameters = UrlQuery.encodeToParameters(Search("kotlin url", 2, listOf("web", "serialization")))
        assertEquals(listOf("kotlin url"), parameters.getAll("q"))
        assertEquals(listOf("2"), parameters.getAll("page"))
        assertEquals(listOf("web", "serialization"), parameters.getAll("tags"))
    }

    @Test
    fun decodeFromKtorUrl() {
        val format = UrlFormat("/repos/{owner}/{repo}/issues")
        val url = Url("https://api.github.com/repos/cometkim/kourl/issues?page=2")
        assertEquals(RepoIssues("cometkim", "kourl", page = 2), format.decodeFromUrl(url))
    }

    @Test
    fun encodeToKtorUrl() {
        val format = UrlFormat("/repos/{owner}/{repo}/issues") {
            baseUrl = "https://api.github.com"
        }
        val url = format.encodeToKtorUrl(RepoIssues("cometkim", "kourl", page = 2))
        assertEquals("api.github.com", url.host)
        assertEquals("/repos/cometkim/kourl/issues", url.encodedPath)
        assertEquals("page=2", url.encodedQuery)
    }
}
