package app.otto.graph

import app.otto.backend.BackendInstallRemoval
import app.otto.backend.BackendRefused
import app.otto.backend.Http
import app.otto.backend.HttpAnswer
import app.otto.backend.HttpRequest
import app.otto.backend.InstallToken
import app.otto.backend.TokenStore
import app.otto.backend.TransportException
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DataDeletionTest {
    private val server = FakeServer()
    private val steps = mutableListOf<String>()
    private val store = FailingTokenStore("old-token")
    private var registrations = 0
    private var registrationFails = false
    private val token = InstallToken(store, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)) {
        if (registrationFails) throw BackendRefused("offline")
        registrations++
        "fresh-token-$registrations"
    }
    private var phoneDeletions = 0
    private var phoneClears = true
    private var callRunning = false
    private val onAnAccount = MutableStateFlow<Boolean?>(false)

    private val unsent = object : UnsentUploads {
        override suspend fun <T> held(work: suspend () -> T): T {
            steps += "held"
            return work().also { steps += "released" }
        }

        override suspend fun withhold() {
            steps += "withheld"
        }
    }

    private val deletion = deletionOf(token)

    private fun deletionOf(token: InstallToken) = DataDeletion(
        token,
        BackendInstallRemoval(server, "https://otto.test"),
        phone = {
            steps += "phone"
            phoneDeletions++
            onAnAccount.value = false
            phoneClears
        },
        unsent,
        callRunning = { callRunning },
        onAnAccount,
        log = DebugLog.Off,
        io = Dispatchers.Unconfined,
    )

    @Test
    fun theServerDeletesFirstThenThePhoneThenAFreshInstallIsRegistered() = runTest {
        server.answer(204)
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete())
        val request = server.sent.single()
        assertEquals("Delete https://otto.test/install Bearer old-token", "${request.method} ${request.url} ${request.headers["Authorization"]}")
        assertEquals(1, phoneDeletions)
        assertEquals("fresh-token-1", store.token)
    }

    @Test
    fun theWholeDeletionRunsWhileUploadsAreHeld() = runTest {
        server.answer(204)
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete())
        assertEquals(listOf("held", "phone", "released"), steps)
    }

    @Test
    fun aPhoneThatCouldNotClearWithholdsWhatIsNotSentYetBeforeUploadsResume() = runTest {
        phoneClears = false
        server.answer(204)
        assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.Deleted), deletion.delete())
        assertEquals(listOf("held", "phone", "withheld", "released"), steps)
    }

    @Test
    fun aPhoneWhoseCarsAreOnAnAccountIsToldThatTheAccountKeepsACopy() = runTest {
        onAnAccount.value = true
        assertTrue(deletion.accountKeepsCopy())
        server.answer(204)
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted, accountKeepsCopy = true), deletion.delete())
        assertFalse(deletion.accountKeepsCopy())
    }

    @Test
    fun aDeleteThatSignedThePhoneOutButDidNotClearItStillKnowsThatTheAccountKeepsACopy() = runTest {
        onAnAccount.value = true
        phoneClears = false
        repeat(2) {
            server.answer(204)
            assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.Deleted), deletion.delete())
            assertEquals(false, onAnAccount.value)
            assertTrue(deletion.accountKeepsCopy())
        }
        phoneClears = true
        server.answer(401)
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted, accountKeepsCopy = true), deletion.delete())
        assertFalse(deletion.accountKeepsCopy())
    }

    @Test
    fun aDeleteThatDidNotReachTheServerFollowsWhereTheCarsAreNow() = runTest {
        onAnAccount.value = true
        server.unreachable = true
        assertEquals(DeletionEnd.NotDone.ServerNotReached, deletion.delete())
        assertTrue(deletion.accountKeepsCopy())
        onAnAccount.value = false
        assertFalse(deletion.accountKeepsCopy())
    }

    @Test
    fun anInstallTheServerNoLongerKnowsCountsAsDeleted() = runTest {
        server.answer(401)
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete())
        assertEquals(1, phoneDeletions)
        assertEquals("fresh-token-1", store.token)
    }

    @Test
    fun aLostConnectionKeepsEveryThingOnThePhone() = runTest {
        server.unreachable = true
        assertEquals(DeletionEnd.NotDone.ServerNotReached, deletion.delete())
        assertNothingDeletedOnThePhone()
    }

    @Test
    fun aServerErrorKeepsEverythingOnThePhone() = runTest {
        server.answer(503)
        assertEquals(DeletionEnd.NotDone.ServerNotReached, deletion.delete())
        assertNothingDeletedOnThePhone()
    }

    @Test
    fun aRunningCallRefusesTheDeleteBeforeTheServerHearsOfIt() = runTest {
        callRunning = true
        assertEquals(DeletionEnd.NotDone.CallRunning, deletion.delete())
        assertEquals(0, server.sent.size)
        assertNothingDeletedOnThePhone()
    }

    @Test
    fun aPhoneThatCouldNotClearKeepsTheOldTokenSoATryAgainFinishes() = runTest {
        server.answer(204)
        phoneClears = false
        assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.Deleted), deletion.delete())
        assertEquals("old-token", store.token)
        server.answer(401)
        phoneClears = true
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete())
        assertEquals(2, phoneDeletions)
        assertEquals("fresh-token-1", store.token)
    }

    @Test
    fun aFreshInstallThatCannotRegisterYetRegistersOnTheNextUse() = runTest {
        server.answer(204)
        registrationFails = true
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete())
        assertEquals(null, store.token)
        registrationFails = false
        assertEquals("fresh-token-1", token.value())
    }

    @Test
    fun aPhoneThatNeverRegisteredDeletesOnlyOnThePhone() = runTest {
        store.token = null
        assertEquals(DeletionEnd.Deleted(ServerPart.NoInstallKnown), deletion.delete())
        assertEquals(0, server.sent.size)
        assertEquals(1, phoneDeletions)
    }

    @Test
    fun aPhoneWithNoTokenThatCouldNotClearDoesNotClaimTheServerDeleted() = runTest {
        store.token = null
        phoneClears = false
        assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.NoInstallKnown), deletion.delete())
        assertEquals(0, server.sent.size)
    }

    @Test
    fun aPhoneWithNoTokenDoesNotSayAnOldTokenStayedWhenTheClearFails() = runTest {
        store.token = null
        store.clearFails = IllegalStateException("the install token could not be saved")
        assertEquals(DeletionEnd.Deleted(ServerPart.NoInstallKnown), deletion.delete())
    }

    @Test
    fun aTokenThatCannotBeClearedStillReportsTheDeleteAndSaysTheOldTokenStayed() = runTest {
        server.answer(204)
        store.clearFails = IllegalStateException("the install token could not be saved")
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted, oldTokenKept = true), deletion.delete())
        assertEquals(1, phoneDeletions)
        assertEquals("old-token", store.token)
        assertEquals(0, registrations)
    }

    @Test
    fun aKeystoreFailureWhileSavingTheFreshTokenStillReportsTheDelete() = runTest {
        server.answer(204)
        store.writeFails = IllegalStateException("keystore key is gone")
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete())
        assertEquals(null, store.token)
    }

    @Test
    fun aTokenThatCannotBeReadDeletesNothing() = runTest {
        store.readFails = IllegalStateException("keystore is locked")
        assertEquals(DeletionEnd.NotDone.TokenUnreadable, deletion.delete())
        assertEquals(0, server.sent.size)
        assertEquals(0, phoneDeletions)
    }

    @Test
    fun aDeletionDuringAFirstRegistrationWaitsAndRemovesTheNewInstallFromTheServer() = runTest {
        store.token = null
        val registrationAnswers = CompletableDeferred<Unit>()
        val firstUse = InstallToken(store, backgroundScope) {
            registrationAnswers.await()
            "fresh-token-${++registrations}"
        }
        server.answer(204)
        val registering = async { firstUse.value() }
        runCurrent()
        val deleting = async { deletionOf(firstUse).delete() }
        runCurrent()
        assertEquals(0, server.sent.size)
        registrationAnswers.complete(Unit)
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deleting.await())
        assertEquals("fresh-token-1", registering.await())
        assertEquals("Bearer fresh-token-1", server.sent.single().headers["Authorization"])
        assertEquals("fresh-token-2", store.token)
    }

    private fun assertNothingDeletedOnThePhone() {
        assertEquals(0, phoneDeletions)
        assertEquals("old-token", store.token)
        assertEquals(0, registrations)
    }
}

private class FakeServer : Http {
    val sent = mutableListOf<HttpRequest>()
    var unreachable = false
    private val answers = ArrayDeque<HttpAnswer>()

    fun answer(status: Int) = answers.addLast(HttpAnswer(status, ""))

    override suspend fun send(request: HttpRequest): HttpAnswer {
        sent += request
        if (unreachable) throw TransportException("the connection dropped", null)
        return answers.removeFirst()
    }
}

private class FailingTokenStore(var token: String?) : TokenStore {
    var readFails: Exception? = null
    var writeFails: Exception? = null
    var clearFails: Exception? = null

    override fun read(): String? {
        readFails?.let { throw it }
        return token
    }

    override fun write(token: String) {
        writeFails?.let { throw it }
        this.token = token
    }

    override fun clear() {
        clearFails?.let { throw it }
        token = null
    }
}
