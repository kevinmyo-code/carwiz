package app.otto.backend

import app.otto.voice.KnowledgeLookup
import app.otto.voice.VehicleKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class BearerCallsTest {
    private val store = MemoryTokenStore()
    private var registered = 0
    private val token = InstallToken(store, registrations()) { "token-${++registered}" }
    private val http = FakeHttp()
    private val calls = BearerCalls(http, token)
    private val request = HttpRequest(HttpMethod.Get, "https://otto.test/vehicle_knowledge", headers = mapOf("Accept" to "application/json"))

    @Test
    fun eachCallCarriesTheInstallTokenBesideItsOwnHeaders() = runTest {
        http.answer(200)
        calls.send(request)
        assertEquals(mapOf("Accept" to "application/json", "Authorization" to "Bearer token-1"), http.sent.single().headers)
    }

    @Test
    fun aRefusedTokenIsForgottenAndTheRefusalReturned() = runTest {
        store.token = "old-token"
        http.answer(401)
        assertEquals(401, calls.send(request).status)
        assertNull(store.token)
    }

    @Test
    fun aRefusalThatNamesAnErrorKeepsTheToken() = runTest {
        store.token = "token-7"
        http.answer(401, """{"error":"invalid_token"}""")
        calls.send(request)
        assertEquals("token-7", store.token)
    }

    @Test
    fun aRefusalOfATokenAlreadyReplacedKeepsTheFreshOne() = runTest {
        store.token = "old-token"
        val replacing = BearerCalls(
            Http {
                token.forget()
                token.value()
                HttpAnswer(401, "")
            },
            token,
        )
        replacing.send(request)
        assertEquals("token-1", store.token)
    }

    @Test
    fun anAcceptedTokenIsKept() = runTest {
        store.token = "token-7"
        http.answer(500)
        calls.send(request)
        assertEquals("token-7", store.token)
    }

    @Test
    fun aTokenStoreThatFailsIsARefusal() = runTest {
        store.readFails = IllegalStateException("keychain locked")
        assertFailsWith<BackendRefused> { calls.send(request) }
        assertEquals(emptyList(), http.sent)
    }

    @Test
    fun aTokenStoreThatFailsMakesRecallsUnavailable() = runTest {
        store.writeFails = IllegalStateException("keychain full")
        val knowledge = BackendVehicleKnowledge(calls, "https://otto.test")
        assertEquals(KnowledgeLookup.Unavailable("the backend could not be reached"), knowledge.lookUp(VehicleKey("BMW", "M3", 2011)))
    }

    @Test
    fun aRegistrationThatCannotConnectFailsAsALostConnection() = runTest {
        http.unreachable = true
        val registering = InstallToken(store, registrations(), BackendRegistration(http, "https://otto.test", InstallDevice.Phone))
        val failure = assertFailsWith<TransportException> { BearerCalls(http, registering).send(request) }
        assertFalse(failure is BackendRefused)
    }
}
