package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class BackendWantedBuildsTest {
    private val http = FakeHttp()

    private fun wanted(platform: Platform = Platform.Android) = BackendWantedBuilds(http, "https://otto.test/", platform)

    @Test
    fun eachPhoneAsksForItsOwnBuildsWithoutAToken() = runTest {
        repeat(2) { http.answer(200, "{}") }
        wanted(Platform.Android).current()
        wanted(Platform.Iphone).current()
        assertEquals(listOf("https://otto.test/app_versions/android", "https://otto.test/app_versions/ios"), http.sent.map { it.url })
        assertEquals(listOf(HttpMethod.Get, HttpMethod.Get), http.sent.map { it.method })
        assertEquals(emptyMap(), http.sent.first().headers)
    }

    @Test
    fun theBuildsAndTheStorePageAreRead() = runTest {
        http.answer(200, """{"minimum_build":7,"recommended_build":9,"store_url":"https://testflight.apple.com/join/otto"}""")
        assertEquals(WantedBuilds(7, 9, "https://testflight.apple.com/join/otto"), wanted(Platform.Iphone).current())
    }

    @Test
    fun aMissingNullOrUnreadableBuildAsksForNoUpdate() = runTest {
        listOf("{}", """{"minimum_build":null,"recommended_build":null,"store_url":null}""", """{"minimum_build":"soon","recommended_build":[9]}""").forEach { body ->
            http.answer(200, body)
            assertEquals(WantedBuilds(null, null, null), wanted().current(), body)
        }
    }

    @Test
    fun aBackendThatDoesNotKnowTheQuestionYetIsARefusal() = runTest {
        http.answer(404)
        assertFailsWith<BackendRefused> { wanted().current() }
    }

    @Test
    fun anAnswerThatIsNotAnObjectIsARefusal() = runTest {
        listOf("<html>", "[]").forEach { body ->
            http.answer(200, body)
            assertFailsWith<BackendRefused>(body) { wanted().current() }
        }
    }
}
