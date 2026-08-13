package io.github.cometkim.kourl.ada

import io.github.cometkim.kourl.UrlFormat
import io.github.cometkim.kourl.UrlQuery
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import com.adaurl.Url as AdaUrl

class AdaUrlInteropTest {

    @Serializable
    data class RepoIssues(
        val owner: String,
        val repo: String,
        val page: Int = 1,
    )

    private val format = UrlFormat("/repos/{owner}/{repo}/issues")

    @Test
    fun decodeFromAdaUrl() {
        AdaUrl.parse("https://api.github.com/repos/cometkim/kourl/issues?page=2")!!.use { url ->
            assertEquals(RepoIssues("cometkim", "kourl", page = 2), format.decodeFromAdaUrl(url))
        }
    }

    @Test
    fun decodeQueryFromAdaUrl() {
        AdaUrl.parse("https://example.com/anything?owner=a&repo=b&page=3")!!.use { url ->
            assertEquals(RepoIssues("a", "b", page = 3), UrlQuery.decodeFromAdaUrl(url))
        }
    }

    @Test
    fun encodeToAdaUrlWithConfiguredBase() {
        val github = UrlFormat("/repos/{owner}/{repo}/issues") {
            baseUrl = "https://api.github.com"
        }
        github.encodeToAdaUrl(RepoIssues("cometkim", "kourl", page = 2)).use { url ->
            assertEquals("https://api.github.com/repos/cometkim/kourl/issues?page=2", url.href)
        }
    }

    @Test
    fun encodeToAdaUrlWithExplicitBase() {
        format.encodeToAdaUrl(RepoIssues("cometkim", "kourl"), base = "https://api.github.com").use { url ->
            assertEquals("https://api.github.com/repos/cometkim/kourl/issues", url.href)
        }
    }
}
