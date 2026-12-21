package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class BackendRegistrationTest {
    private val http = FakeHttp()
    private val registration = BackendRegistration(http, "https://otto.test/", InstallDevice.Phone)

    @Test
    fun registeringPostsTheDeviceToInstallsAndReturnsTheToken() = runTest {
        http.answer(201, """{"install_id": "abc", "token": "fresh-token"}""")
        assertEquals("fresh-token", registration.register())
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/installs", sent.method to sent.url)
        assertEquals(emptyMap(), sent.headers)
        assertEquals("""{"device":"phone"}""", sent.json)
    }

    @Test
    fun aGooglePlayTestDeviceSaysSoWhenItRegisters() = runTest {
        http.answer(201, """{"install_id": "abc", "token": "robot-token"}""")
        BackendRegistration(http, "https://otto.test", InstallDevice.TestLab).register()
        assertEquals("""{"device":"test_lab"}""", http.sent.single().json)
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
}
