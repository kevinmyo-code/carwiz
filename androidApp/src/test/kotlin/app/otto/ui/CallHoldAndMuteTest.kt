package app.otto.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.HoldCause
import kotlin.test.Test
import kotlin.test.assertEquals

class CallHoldAndMuteTest : CallScreenRig() {
    @Test
    fun aMutedCallSaysMutedWhereOttoWouldListen() {
        show(pickedUp.copy(muted = true))
        compose.onNodeWithText("MUTED").assertExists()
        compose.onNodeWithText("LISTENING").assertDoesNotExist()
    }

    @Test
    fun aMutedCallStillSaysWhenOttoTalks() {
        show(pickedUp.copy(call = CallState.Speaking, muted = true))
        compose.onNodeWithText("TALKING").assertExists()
        compose.onNodeWithText("Mute").assertIsOn()
    }

    @Test
    fun aMutedCallLetsTheUserTypeToOtto() {
        show(pickedUp.copy(muted = true))
        compose.onNodeWithText("Message Otto").performTextInput("Is it safe to drive?")
        compose.onNodeWithContentDescription("Send").performClick()
        assertEquals(listOf("Is it safe to drive?"), typed)
    }

    @Test
    fun inChatOnlyMuteIsOffAndCannotBeTapped() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly, muted = true))
        compose.onNodeWithText("Mute").assertIsNotEnabled()
        compose.onNodeWithText("Mute").assertIsOff()
        compose.onNodeWithText("LISTENING").assertExists()
    }

    @Test
    fun aHoldWinsOverMuteAndMuteStaysOn() {
        show(pickedUp.copy(muted = true, hold = HoldCause.LossTransient))
        compose.onNodeWithText("ON HOLD").assertExists()
        compose.onNodeWithText("MUTED").assertDoesNotExist()
        compose.onNodeWithText("Mute").assertIsOn()
    }

    @Test
    fun aCallHeldForAPhoneCallSaysOnHold() {
        show(pickedUp.copy(hold = HoldCause.LossTransient))
        compose.onNodeWithText("ON HOLD").assertExists()
        compose.onNodeWithText("LISTENING").assertDoesNotExist()
        compose.onNodeWithText("Tap Speaker to resume").assertDoesNotExist()
    }

    @Test
    fun aCallHeldByALastingLossTellsTheUserHowToResume() {
        show(pickedUp.copy(hold = HoldCause.Loss))
        compose.onNodeWithText("ON HOLD").assertExists()
        compose.onNodeWithText("Tap Speaker to resume").assertIsDisplayed()
    }

    @Test
    fun aCallHeldBecauseFocusWasRefusedTellsTheUserHowToResume() {
        show(pickedUp.copy(hold = HoldCause.Refused))
        compose.onNodeWithText("Tap Speaker to resume").assertIsDisplayed()
    }

    @Test
    fun aHeldCallInChatOnlyStillSaysWhatOttoIsDoing() {
        show(pickedUp.copy(hold = HoldCause.Loss, mode = AudioMode.ChatOnly))
        compose.onNodeWithText("LISTENING").assertExists()
        compose.onNodeWithText("Tap Speaker to resume").assertDoesNotExist()
    }

    @Test
    fun anEndedCallSaysEndedEvenIfItWasHeld() {
        show(pickedUp.copy(call = CallState.Ended, hold = HoldCause.Loss))
        compose.onNodeWithText("CALL ENDED").assertExists()
        compose.onNodeWithText("Tap Speaker to resume").assertDoesNotExist()
    }
}
