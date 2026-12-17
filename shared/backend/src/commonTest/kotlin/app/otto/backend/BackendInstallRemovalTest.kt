package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class BackendInstallRemovalTest {
    private val http = FakeHttp()
    private val removal = BackendInstallRemoval(http, "https://otto.test")

    @Test
    fun removingDeletesTheInstallWithItsToken() = runTest {
        http.answer(204)
        removal.remove("old-token")
        val sent = http.sent.single()
        assertEquals(HttpMethod.Delete to "https://otto.test/install", sent.method to sent.url)
        assertEquals(mapOf("Authorization" to "Bearer old-token"), sent.headers)
    }

    @Test
    fun anUnknownTokenMeansTheInstallIsAlreadyGone() = runTest {
        http.answer(401)
        removal.remove("deleted-token")
    }

    @Test
    fun aServerErrorFailsAsATransportError() = runTest {
        listOf(503, 500, 404).forEach { status ->
            http.answer(status)
            assertFailsWith<TransportException> { removal.remove("old-token") }
        }
    }

    @Test
    fun aLostConnectionFailsAsATransportError() = runTest {
        http.unreachable = true
        assertFailsWith<TransportException> { removal.remove("old-token") }
    }

    @Test
    fun aRemovalAsksOnlyForTheStatus() = runTest {
        http.answer(204)
        removal.remove("old-token")
        assertEquals(AnswerUse.StatusOnly, http.sent.single().answer)
    }
}
