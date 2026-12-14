package app.otto.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.MicAccess
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals

class CallNoticesTest : CallScreenRig() {
    @Test
    fun withTheMicrophoneDeniedTheCallSaysWhyItIsChatOnly() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly), mic = MicAccess.AskAgain)
        compose.onNodeWithText(MIC_OFF, substring = true).assertExists()
        compose.onNodeWithText("Tap Speaker to allow it.", substring = true).assertExists()
        compose.onNodeWithText("App settings").assertDoesNotExist()
    }

    @Test
    fun aMicrophoneThatMayBeDeniedForGoodOffersTheDialogAndTheAppSettings() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly), mic = MicAccess.InSettings)
        compose.onNodeWithText(MIC_OFF, substring = true).assertExists()
        compose.onNodeWithText("Tap Speaker to allow it. If Android does not ask", substring = true).assertExists()
        compose.onNodeWithText("App settings").performClick()
        assertEquals(1, openedSettings)
    }

    @Test
    fun withTheMicrophoneAllowedChatOnlyNeedsNoExplaining() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly))
        compose.onNodeWithText(MIC_OFF, substring = true).assertDoesNotExist()
    }

    @Test
    fun withNotificationsOffTheCallSaysItKeepsGoingUnseen() {
        show(pickedUp, notificationsOff = true)
        compose.onNodeWithText(NOTIFICATIONS_OFF, substring = true).assertExists()
        compose.onNodeWithText("App settings").performClick()
        assertEquals(1, openedSettings)
    }

    @Test
    fun anEndedCallNeedsNoNotificationNotice() {
        show(pickedUp.copy(call = CallState.Ended), notificationsOff = true)
        compose.onNodeWithText(NOTIFICATIONS_OFF, substring = true).assertDoesNotExist()
    }

    @Test
    fun withNotificationsOnTheCallShowsNoNotice() {
        show(pickedUp)
        compose.onNodeWithText(NOTIFICATIONS_OFF, substring = true).assertDoesNotExist()
    }

    @Test
    fun inALongCallTheNoticesStayInView() {
        val long = List(20) { TranscriptLine(if (it % 2 == 0) Who.Otto else Who.User, "Line $it about the catalyst.") }
        show(pickedUp.copy(transcript = long, mode = AudioMode.ChatOnly, photoTrouble = PhotoTrouble.Unreadable), mic = MicAccess.InSettings)
        compose.onNodeWithText("Line 19 about the catalyst.").assertIsDisplayed()
        compose.onNodeWithText("Otto could not open that photo", substring = true).assertIsDisplayed()
        compose.onNodeWithText("App settings").assertIsDisplayed()
    }
}
