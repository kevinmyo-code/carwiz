package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

@OptIn(ExperimentalCoroutinesApi::class)
class InstallTokenTest {
    private var registered = 0
    private val store = MemoryTokenStore()
    private val token = InstallToken(store) { "token-${++registered}" }

    @Test
    fun theFirstAskRegistersAndLaterAsksReuseTheSavedToken() = runTest {
        assertEquals("token-1", token.value())
        assertEquals("token-1", token.value())
        assertEquals(1, registered)
        assertEquals("token-1", store.token)
    }

    @Test
    fun aForgottenTokenIsReplacedByANewRegistration() = runTest {
        token.value()
        token.forget("token-1")
        assertNull(token.stored())
        assertEquals("token-2", token.value())
    }

    @Test
    fun askingTwiceAtOnceRegistersOnce() = runTest {
        val slow = InstallToken(store) {
            yield()
            "token-${++registered}"
        }
        assertEquals(listOf("token-1", "token-1"), List(2) { async { slow.value() } }.awaitAll())
        assertEquals(1, registered)
    }

    @Test
    fun forgettingARefusedTokenKeepsADifferentStoredToken() = runTest {
        store.token = "fresh-token"
        token.forget("stale-token")
        assertEquals("fresh-token", store.token)
        token.forget("fresh-token")
        assertNull(store.token)
    }

    @Test
    fun aLate401OnTheStaleTokenDuringARegistrationKeepsTheFreshToken() = runTest {
        val answer = CompletableDeferred<String>()
        val registering = InstallToken(store) { answer.await() }
        val fresh = async { registering.value() }
        runCurrent()
        val late = async { registering.forget("stale-token") }
        runCurrent()
        answer.complete("fresh-token")
        late.await()
        assertEquals("fresh-token", fresh.await())
        assertEquals("fresh-token", store.token)
    }

    @Test
    fun readingTheStoredTokenWaitsForARegistrationInFlight() = runTest {
        val answer = CompletableDeferred<String>()
        val registering = InstallToken(store) { answer.await() }
        async { registering.value() }
        runCurrent()
        val read = async { registering.stored() }
        runCurrent()
        assertFalse(read.isCompleted)
        answer.complete("fresh-token")
        assertEquals("fresh-token", read.await())
    }
}
