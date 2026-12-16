package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class BackendRegistrationTest {
    private val http = FakeHttp()
    private val registration = BackendRegistration(http, "https://otto.test/")

    @Test
    fun registeringPostsAnEmptyBodyToInstallsAndReturnsTheToken() = runTest {
        http.answer(201, """{"install_id": "abc", "token": "fresh-token"}""")
        assertEquals("fresh-token", registration.register())
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/installs", sent.method to sent.url)
        assertEquals(emptyMap(), sent.headers)
        assertNull(sent.json)
    }

    @Test
    fun aRefusalOrAnAnswerWithoutATokenFailsAsATransportError() = runTest {
        listOf(503 to "", 201 to """{"install_id": "abc"}""", 201 to "<html>", 201 to "[]").forEach { (status, body) ->
            http.answer(status, body)
            assertFailsWith<BackendRefused> { registration.register() }
        }
    }

    @Test
    fun anUnreachableBackendFailsWithTheTransportError() = runTest {
        http.unreachable = true
        assertFailsWith<TransportException> { registration.register() }
    }

    @Test
    fun aCreatedAnswerWhoseBodyCannotBeReadFailsAsATransportError() = runTest {
        http.answerWithUnreadBody(201)
        assertFailsWith<TransportException> { registration.register() }
    }
}
