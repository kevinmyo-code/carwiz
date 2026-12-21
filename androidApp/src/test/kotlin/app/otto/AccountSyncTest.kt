package app.otto

import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import app.otto.backend.AccountState
import app.otto.model.CarId
import app.otto.privacy.DeletionEnd
import app.otto.privacy.ServerPart
import app.otto.sync.SyncAnswer
import app.otto.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = SignedInTestApplication::class, qualifiers = "w360dp-h780dp")
class AccountSyncTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<SyncTestApplication>()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun launch() {
        Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.waitForIdle()
    }

    private fun <T> Deferred<T>.awaited(): T {
        val deadline = System.nanoTime() + WAIT_NS
        while (!isCompleted && System.nanoTime() < deadline) {
            idle()
            Thread.sleep(POLL_MS)
        }
        check(isCompleted) { "still not done after $WAIT_NS ns" }
        return runBlocking { await() }
    }

    @Test
    fun aSignedInAppSyncsFromItsStart() {
        idle()
        assertEquals(1, app.server.asks)
        assertEquals(SyncState.Working, app.phoneSync.state.value)
        app.server.answer.complete(SyncAnswer.NotSetUp)
        idle()
        assertEquals(SyncState.NotSetUp, app.phoneSync.state.value)
    }

    @Test
    @Config(application = SyncTestApplication::class)
    fun aSignedOutAppAsksTheBackendForNothing() {
        launch()
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        idle()
        assertEquals(0, app.server.asks)
        assertEquals(SyncState.Off, app.phoneSync.state.value)
    }

    @Test
    fun settingsShowsHowSyncGoes() {
        app.server.answer.complete(SyncAnswer.NotSetUp)
        launch()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Sync isn't set up yet. Your cars and notes stay on this phone.").performScrollTo().assertExists()
    }

    @Test
    fun deleteMyDataWaitsForASyncThatRunsThenSignsOutAndStopsSync() {
        idle()
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        val deleting = CoroutineScope(Dispatchers.Default).async { app.dataDeletion.delete(accountKeepsCopy = true) }
        repeat(20) {
            idle()
            Thread.sleep(POLL_MS)
        }
        assertFalse(deleting.isCompleted)
        assertEquals(1, app.graph.garage.garage.value?.cars?.size)
        assertIs<AccountState.SignedIn>(app.account.state.value)

        app.server.answer.complete(SyncAnswer.NotSetUp)
        assertEquals(DeletionEnd.Deleted(ServerPart.NoInstallKnown, accountKeepsCopy = true), deleting.awaited())
        idle()
        assertEquals(AccountState.SignedOut, app.account.state.value)
        assertEquals(0, app.graph.garage.garage.value?.cars?.size)
        assertEquals(1, app.server.asks)
        assertEquals(SyncState.Off, app.phoneSync.state.value)
    }

    private companion object {
        const val WAIT_NS = 10_000_000_000L
        const val POLL_MS = 10L
    }
}
