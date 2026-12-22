package app.otto.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import app.otto.voice.PastCall
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
class TranscriptScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    private fun show(call: PastCall = pastCall(), callLive: Boolean = false, synced: Boolean = false) = compose.setContent {
        OttoTheme {
            TranscriptScreen(call, callLive, synced, onCall = { taps += "call" }, onDelete = { taps += "delete" }, onBack = { taps += "back" })
        }
    }

    @Test
    fun theTitleNamesTheCarAndTheLabelGivesTheLength() {
        show()
        compose.onNodeWithText("Call about Mum's Corolla").assertExists()
        compose.onNodeWithText(" · 4 min", substring = true).assertExists()
    }

    @Test
    fun aCallWithNoCarIsACallWithOtto() {
        show(pastCall(car = null))
        compose.onNodeWithText("Call with Otto").assertExists()
    }

    @Test
    fun eachLineNamesItsSpeakerAndItsCallTime() {
        show()
        compose.onNodeWithText("Otto · 0:00").assertExists()
        compose.onNodeWithText("You · 0:03").assertExists()
        compose.onNodeWithText("The engine light came on.").assertExists()
        compose.onNodeWithText("Otto · 1:12").assertExists()
        compose.onNodeWithText("I see P0420. That is the catalyst.").assertExists()
    }

    @Test
    fun aPhotoShowsAsSentWithoutTheImage() {
        show()
        compose.onNodeWithText("You · 0:41").assertExists()
        compose.onNodeWithText("Photo sent to Otto").assertExists()
    }

    @Test
    fun theWideButtonCallsOtto() {
        show()
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun duringACallTheWideButtonReturnsToIt() {
        show(callLive = true)
        compose.onNodeWithText("Return to call").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun deletingTheCallAsksFirstAndThenDeletes() {
        show()
        compose.onNodeWithContentDescription("Delete this call").performClick()
        assertEquals(emptyList(), taps)
        compose.onNodeWithText("Otto deletes its transcript from this phone and any copy sent to Otto's server, and forgets what Otto learned only from this call.").assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf("delete"), taps)
    }

    @Test
    fun deletingTheCallWhileSignedInSaysThatItGoesOnAllPhones() {
        show(synced = true)
        compose.onNodeWithContentDescription("Delete this call").performClick()
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertExists()
    }

    @Test
    fun deletingTheCallWhileSignedOutSaysNothingOfOtherPhones() {
        show()
        compose.onNodeWithContentDescription("Delete this call").performClick()
        compose.onNodeWithText("Delete this call?").assertExists()
        compose.onNodeWithText("You're signed in", substring = true).assertDoesNotExist()
    }

    @Test
    fun backReturnsToPastCalls() {
        show()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf("back"), taps)
    }
}
