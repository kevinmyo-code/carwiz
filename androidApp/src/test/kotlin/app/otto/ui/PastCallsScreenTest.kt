package app.otto.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PastCallsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<PastCall>()
    private var backs = 0
    private var deletedAll = 0

    private fun show(calls: PastCalls, synced: Boolean = false) = compose.setContent {
        OttoTheme {
            PastCallsScreen(calls, synced, onOpen = { opened += it }, onDeleteAll = { deletedAll++ }, onBack = { backs++ })
        }
    }

    @Test
    fun eachRowShowsTheCarTheLengthAndWhatTheCallWasAbout() {
        show(PastCalls.Kept(listOf(pastCall(car = "GTI", question = "Is it safe to drive?", length = 42.seconds))))
        compose.onNodeWithText("GTI · 42 s", substring = true).assertExists()
        compose.onNodeWithText("Is it safe to drive?").assertExists()
    }

    @Test
    fun aCallWithNoCarLeavesTheCarOut() {
        show(PastCalls.Kept(listOf(pastCall(car = null, length = 42.seconds))))
        compose.onNodeWithText("42 s").assertExists()
        compose.onNodeWithText("Corolla", substring = true).assertDoesNotExist()
    }

    @Test
    fun tappingARowOpensThatCall() {
        val older = pastCall(car = "GTI", question = "Is it safe to drive?", started = Instant.parse("2026-12-10T17:30:00Z"))
        show(PastCalls.Kept(listOf(pastCall(), older)))
        compose.onNodeWithText("Is it safe to drive?").performClick()
        assertEquals(listOf(older), opened)
    }

    @Test
    fun withNoCallsTheScreenSaysSo() {
        show(PastCalls.Kept(emptyList()))
        compose.onNodeWithText("No calls yet.").assertExists()
    }

    @Test
    fun anUnreadableHistorySaysSoAndShowsNoEmptyList() {
        show(PastCalls.Unreadable)
        compose.onNodeWithText("Otto could not read your past calls.").assertExists()
        compose.onNodeWithText("No calls yet.").assertDoesNotExist()
    }

    @Test
    fun deleteAllCallsAsksFirstAndThenDeletes() {
        show(PastCalls.Kept(listOf(pastCall())))
        compose.onNodeWithText("Delete all calls").performClick()
        assertEquals(0, deletedAll)
        compose.onNodeWithText("Otto deletes every call transcript from this phone and any copy sent to Otto's server, and forgets everything he remembers about you and your cars, also what you typed in.").assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, deletedAll)
    }

    @Test
    fun deletingAllCallsWhileSignedInSaysWhatHappensOnTheOtherPhones() {
        show(PastCalls.Unreadable, synced = true)
        compose.onNodeWithText("Delete all calls").performClick()
        compose.onNodeWithText("You're signed in, so Otto forgets this on all your phones. The calls saved on your other phones stay.").assertExists()
    }

    @Test
    fun deletingAllCallsWhileSignedOutSaysNothingOfOtherPhones() {
        show(PastCalls.Unreadable)
        compose.onNodeWithText("Delete all calls").performClick()
        compose.onNodeWithText("Delete all calls?").assertExists()
        compose.onNodeWithText("You're signed in", substring = true).assertDoesNotExist()
    }

    @Test
    fun cancellingKeepsEveryCall() {
        show(PastCalls.Kept(listOf(pastCall())))
        compose.onNodeWithText("Delete all calls").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, deletedAll)
        compose.onNodeWithText("Delete all calls?").assertDoesNotExist()
    }

    @Test
    fun anUnreadableHistoryCanStillBeDeleted() {
        show(PastCalls.Unreadable)
        compose.onNodeWithText("Delete all calls").performClick()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, deletedAll)
    }

    @Test
    fun withNoCallsThereIsNothingToDelete() {
        show(PastCalls.Kept(emptyList()))
        compose.onNodeWithText("Delete all calls").assertDoesNotExist()
    }

    @Test
    fun backLeaves() {
        show(PastCalls.Kept(emptyList()))
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }
}
