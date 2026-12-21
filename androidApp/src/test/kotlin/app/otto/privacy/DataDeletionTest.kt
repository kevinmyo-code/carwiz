package app.otto.privacy

import app.otto.backend.BackendInstallRemoval
import app.otto.backend.BackendRefused
import app.otto.backend.InstallToken
import app.otto.backend.MemoryTokenStore
import app.otto.backend.OkHttpCalls
import app.otto.obd.DebugLog
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class DataDeletionTest {
    private val server = MockWebServer().apply { start() }
    private val store = MemoryTokenStore("old-token")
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

    private val deletion = DataDeletion(
        token,
        BackendInstallRemoval(OkHttpCalls(OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build()), server.url("/").toString()),
        phone = {
            phoneDeletions++
            phoneClears
        },
        callRunning = { callRunning },
        log = DebugLog.Off,
    )

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun theServerDeletesFirstThenThePhoneThenAFreshInstallIsRegistered() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete(accountKeepsCopy = false))
        val request = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("DELETE /install Bearer old-token", "${request.method} ${request.path} ${request.getHeader("Authorization")}")
        assertEquals(1, phoneDeletions)
        assertEquals("fresh-token-1", store.token)
    }

    @Test
    fun theWholeDeletionRunsWhileTranscriptUploadsAreHeld() = runTest {
        val steps = mutableListOf<String>()
        val held = DataDeletion(
            token,
            BackendInstallRemoval(OkHttpCalls(OkHttpClient()), server.url("/").toString()),
            phone = { true.also { steps += "phone" } },
            callRunning = { false },
            log = DebugLog.Off,
            uploadsHeld = { work ->
                steps += "held"
                work().also { steps += "released" }
            },
        )
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), held.delete(accountKeepsCopy = false))
        assertEquals(listOf("held", "phone", "released"), steps)
    }

    @Test
    fun aPhoneThatCouldNotClearWithholdsCallsNotSentYetBeforeUploadsResume() = runTest {
        val steps = mutableListOf<String>()
        val held = DataDeletion(
            token,
            BackendInstallRemoval(OkHttpCalls(OkHttpClient()), server.url("/").toString()),
            phone = { false.also { steps += "phone" } },
            callRunning = { false },
            log = DebugLog.Off,
            uploadsHeld = { work ->
                steps += "held"
                work().also { steps += "released" }
            },
            withholdUnsent = { true.also { steps += "withheld" } },
        )
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.Deleted), held.delete(accountKeepsCopy = false))
        assertEquals(listOf("held", "phone", "withheld", "released"), steps)
    }

    @Test
    fun aSignedInPhoneIsToldThatItsAccountKeepsACopy() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted, accountKeepsCopy = true), deletion.delete(accountKeepsCopy = true))
        assertEquals(1, phoneDeletions)
    }

    @Test
    fun anInstallTheServerNoLongerKnowsCountsAsDeleted() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete(accountKeepsCopy = false))
        assertEquals(1, phoneDeletions)
        assertEquals("fresh-token-1", store.token)
    }

    @Test
    fun aLostConnectionKeepsEveryThingOnThePhone() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(DeletionEnd.NotDone.ServerNotReached, deletion.delete(accountKeepsCopy = false))
        assertNothingDeletedOnThePhone()
    }

    @Test
    fun aServerErrorKeepsEverythingOnThePhone() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(DeletionEnd.NotDone.ServerNotReached, deletion.delete(accountKeepsCopy = false))
        assertNothingDeletedOnThePhone()
    }

    @Test
    fun aRunningCallRefusesTheDeleteBeforeTheServerHearsOfIt() = runTest {
        callRunning = true
        assertEquals(DeletionEnd.NotDone.CallRunning, deletion.delete(accountKeepsCopy = false))
        assertEquals(0, server.requestCount)
        assertNothingDeletedOnThePhone()
    }

    @Test
    fun aPhoneThatCouldNotClearKeepsTheOldTokenSoATryAgainFinishes() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        phoneClears = false
        assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.Deleted), deletion.delete(accountKeepsCopy = false))
        assertEquals("old-token", store.token)
        server.enqueue(MockResponse().setResponseCode(401))
        phoneClears = true
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete(accountKeepsCopy = false))
        assertEquals(2, phoneDeletions)
        assertEquals("fresh-token-1", store.token)
    }

    @Test
    fun aFreshInstallThatCannotRegisterYetRegistersOnTheNextUse() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        registrationFails = true
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete(accountKeepsCopy = false))
        assertEquals(null, store.token)
        registrationFails = false
        assertEquals("fresh-token-1", token.value())
    }

    @Test
    fun aPhoneThatNeverRegisteredDeletesOnlyOnThePhone() = runTest {
        store.token = null
        assertEquals(DeletionEnd.Deleted(ServerPart.NoInstallKnown), deletion.delete(accountKeepsCopy = false))
        assertEquals(0, server.requestCount)
        assertEquals(1, phoneDeletions)
    }

    @Test
    fun aPhoneWithNoTokenThatCouldNotClearDoesNotClaimTheServerDeleted() = runTest {
        store.token = null
        phoneClears = false
        assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.NoInstallKnown), deletion.delete(accountKeepsCopy = false))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun aPhoneWithNoTokenDoesNotSayAnOldTokenStayedWhenTheClearFails() = runTest {
        store.token = null
        store.clearFails = IllegalStateException("the install token could not be saved")
        assertEquals(DeletionEnd.Deleted(ServerPart.NoInstallKnown), deletion.delete(accountKeepsCopy = false))
    }

    @Test
    fun aTokenThatCannotBeClearedStillReportsTheDeleteAndSaysTheOldTokenStayed() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        store.clearFails = IllegalStateException("the install token could not be saved")
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted, oldTokenKept = true), deletion.delete(accountKeepsCopy = false))
        assertEquals(1, phoneDeletions)
        assertEquals("old-token", store.token)
        assertEquals(0, registrations)
    }

    @Test
    fun aKeystoreFailureWhileSavingTheFreshTokenStillReportsTheDelete() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        store.writeFails = GeneralSecurityException("keystore key is gone")
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deletion.delete(accountKeepsCopy = false))
        assertEquals(null, store.token)
    }

    @Test
    fun aTokenThatCannotBeReadDeletesNothing() = runTest {
        store.readFails = ProviderException("keystore is locked")
        assertEquals(DeletionEnd.NotDone.TokenUnreadable, deletion.delete(accountKeepsCopy = false))
        assertEquals(0, server.requestCount)
        assertEquals(0, phoneDeletions)
    }

    @Test
    fun aDeletionDuringAFirstRegistrationWaitsAndRemovesTheNewInstallFromTheServer() = runBlocking {
        store.token = null
        val registrationStarted = CompletableDeferred<Unit>()
        val registrationAnswers = CompletableDeferred<Unit>()
        val firstUse = InstallToken(store, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)) {
            registrationStarted.complete(Unit)
            registrationAnswers.await()
            "fresh-token-${++registrations}"
        }
        val during = DataDeletion(
            firstUse,
            BackendInstallRemoval(OkHttpCalls(OkHttpClient()), server.url("/").toString()),
            phone = { true.also { phoneDeletions++ } },
            callRunning = { false },
            log = DebugLog.Off,
        )
        server.enqueue(MockResponse().setResponseCode(204))
        val registering = launch(Dispatchers.Default) { firstUse.value() }
        registrationStarted.await()
        val deleting = async(Dispatchers.Default) { during.delete(accountKeepsCopy = false) }
        delay(100)
        registrationAnswers.complete(Unit)
        assertEquals(DeletionEnd.Deleted(ServerPart.Deleted), deleting.await())
        registering.join()
        assertEquals("Bearer fresh-token-1", checkNotNull(server.takeRequest(5, TimeUnit.SECONDS)).getHeader("Authorization"))
        assertEquals("fresh-token-2", store.token)
    }

    private fun assertNothingDeletedOnThePhone() {
        assertEquals(0, phoneDeletions)
        assertEquals("old-token", store.token)
        assertEquals(0, registrations)
    }
}
