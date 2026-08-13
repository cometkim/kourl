package io.github.cometkim.kourl

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UrlFormatTest {

    @Serializable
    enum class IssueState {
        @SerialName("open") Open,
        @SerialName("closed") Closed,
    }

    @Serializable
    data class RepoIssues(
        val owner: String,
        val repo: String,
        val state: IssueState = IssueState.Open,
        val page: Int = 1,
        val labels: List<String> = emptyList(),
    )

    private val format = UrlFormat("/repos/{owner}/{repo}/issues")

    @Test
    fun encodeSplitsPathAndQuery() {
        val url = format.encodeToUrl(
            RepoIssues(
                owner = "cometkim",
                repo = "kourl",
                state = IssueState.Closed,
                page = 2,
                labels = listOf("bug", "help wanted"),
            ),
        )
        assertEquals("/repos/cometkim/kourl/issues?state=closed&page=2&labels=bug&labels=help%20wanted", url)
    }

    @Test
    fun decodeJoinsPathAndQuery() {
        val decoded = format.decodeFromUrl<RepoIssues>(
            "/repos/cometkim/kourl/issues?state=closed&page=2&labels=bug&labels=help%20wanted",
        )
        val expected = RepoIssues("cometkim", "kourl", IssueState.Closed, 2, listOf("bug", "help wanted"))
        assertEquals(expected, decoded)
    }

    @Test
    fun defaultsProduceBareUrl() {
        assertEquals("/repos/a/b/issues", format.encodeToUrl(RepoIssues(owner = "a", repo = "b")))
    }

    @Test
    fun decodeUsesDefaultsForMissingQuery() {
        val decoded = format.decodeFromUrl<RepoIssues>("/repos/a/b/issues")
        assertEquals(RepoIssues("a", "b"), decoded)
    }

    @Test
    fun decodeAcceptsAbsoluteUrl() {
        val decoded = format.decodeFromUrl<RepoIssues>(
            "https://api.github.com/repos/cometkim/kourl/issues?page=3",
        )
        assertEquals(RepoIssues("cometkim", "kourl", page = 3), decoded)
    }

    @Test
    fun decodeIgnoresFragment() {
        val decoded = format.decodeFromUrl<RepoIssues>("/repos/a/b/issues?page=2#discussion")
        assertEquals(RepoIssues("a", "b", page = 2), decoded)
    }

    @Test
    fun baseUrlIsPrepended() {
        val github = UrlFormat("/repos/{owner}/{repo}/issues") {
            baseUrl = "https://api.github.com"
        }
        assertEquals(
            "https://api.github.com/repos/a/b/issues?page=2",
            github.encodeToUrl(RepoIssues("a", "b", page = 2)),
        )
    }

    @Test
    fun pathMismatchFails() {
        assertFailsWith<UrlSerializationException> {
            format.decodeFromUrl<RepoIssues>("/users/cometkim?page=2")
        }
    }

    @Test
    fun unknownQueryKeyFailsByDefault() {
        assertFailsWith<UrlSerializationException> {
            format.decodeFromUrl<RepoIssues>("/repos/a/b/issues?utm_source=twitter")
        }
    }

    @Test
    fun unknownQueryKeyIgnoredWhenConfigured() {
        val lenient = UrlFormat("/repos/{owner}/{repo}/issues") { ignoreUnknownKeys = true }
        assertEquals(
            RepoIssues("a", "b"),
            lenient.decodeFromUrl<RepoIssues>("/repos/a/b/issues?utm_source=twitter"),
        )
    }

    @Serializable
    data class Doc(val page: String = "index")

    @Test
    fun pathVariablesEncodeEvenWhenDefault() {
        val docs = UrlFormat("/docs/{page}")
        assertEquals("/docs/index", docs.encodeToUrl(Doc()))
    }

    @Serializable
    data class Search(val q: String, val tags: List<String> = emptyList())

    @Test
    fun commaModeInQueryPart() {
        val search = UrlFormat("/search") { arrayMode = ArrayMode.CommaSeparated }
        val url = search.encodeToUrl(Search(q = "kotlin", tags = listOf("web", "url")))
        assertEquals("/search?q=kotlin&tags=web,url", url)
        assertEquals(Search("kotlin", listOf("web", "url")), search.decodeFromUrl<Search>(url))
    }

    @Test
    fun templateWithoutVariables() {
        val search = UrlFormat("/search")
        assertEquals("/search?q=kotlin", search.encodeToUrl(Search(q = "kotlin")))
        assertEquals(Search("kotlin"), search.decodeFromUrl<Search>("/search?q=kotlin"))
    }
}
