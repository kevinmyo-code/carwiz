package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

class InstallTokenTest {
    private var registered = 0
    private val store = MemoryTokenStore()
    private val token = InstallToken(store, registrations()) { "token-${++registered}" }
    private val registrationAnswers = CompletableDeferred<Unit>()
    private val slow = InstallToken(store, registrations()) {
        registrationAnswers.await()
        "token-${++registered}"
    }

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
        token.forget()
        assertNull(token.stored())
        assertEquals("token-2", token.value())
    }

    @Test
    fun askingTwiceAtOnceRegistersOnce() = runTest {
        val yielding = InstallToken(store, registrations()) {
            yield()
            "token-${++registered}"
        }
        assertEquals(listOf("token-1", "token-1"), List(2) { async { yielding.value() } }.awaitAll())
        assertEquals(1, registered)
    }

    @Test
    fun theStoredTokenWaitsForARegistrationInFlight() = runTest {
        val registering = async { slow.value() }
        yield()
        val stored = async { slow.stored() }
        yield()
        registrationAnswers.complete(Unit)
        assertEquals("token-1", stored.await())
        registering.await()
    }

    @Test
    fun aTokenTheStoreCouldNotKeepIsReusedWithoutRegisteringAgain() = runTest {
        store.dropsWrites = true
        assertEquals("token-1", token.value())
        assertEquals("token-1", token.value())
        assertEquals(1, registered)
    }

    @Test
    fun aRefusedTokenTheStoreCouldNotKeepIsReplaced() = runTest {
        store.dropsWrites = true
        token.value()
        token.forgetRefused("token-1")
        assertEquals("token-2", token.value())
    }

    @Test
    fun aRefusedTokenIsForgotten() = runTest {
        token.value()
        token.forgetRefused("token-1")
        assertNull(store.token)
    }

    @Test
    fun aLateRefusalOfAnOldTokenKeepsTheFreshOne() = runTest {
        store.token = "old-token"
        token.forget()
        assertEquals("token-1", token.value())
        token.forgetRefused("old-token")
        assertEquals("token-1", store.token)
    }

    @Test
    fun aRefusalOfAnOldTokenDuringARegistrationKeepsTheFreshOne() = runTest {
        val registering = async { slow.value() }
        yield()
        val refused = async { slow.forgetRefused("old-token") }
        yield()
        registrationAnswers.complete(Unit)
        refused.await()
        assertEquals("token-1", registering.await())
        assertEquals("token-1", store.token)
    }

    @Test
    fun aKnownTokenIsReadFromTheStoreOnce() = runTest {
        store.token = "saved-token"
        repeat(3) { assertEquals("saved-token", token.value()) }
        assertEquals("saved-token", token.stored())
        assertEquals(1, store.reads)
    }

    @Test
    fun aTokenForgottenAfterItWasReadIsNotServedFromMemory() = runTest {
        store.token = "saved-token"
        token.value()
        token.forget()
        assertEquals("token-1", token.value())
    }

    @Test
    fun anAskerThatGivesUpMidRegistrationStillLeavesTheNewTokenSaved() = runTest {
        val asking = async { slow.value() }
        yield()
        asking.cancel()
        yield()
        registrationAnswers.complete(Unit)
        assertEquals("token-1", store.token)
        assertEquals("token-1", slow.value())
        assertEquals(1, registered)
    }
}
