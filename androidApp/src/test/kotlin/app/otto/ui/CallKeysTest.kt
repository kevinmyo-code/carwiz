package app.otto.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.HoldCause
import kotlin.test.Test
import kotlin.test.assertEquals

class CallKeysTest : CallScreenRig() {
    @Test
    fun theSpeakerKeyTurnsTheSpeakerOff() {
        show(pickedUp)
        compose.onNodeWithText("Speaker").assertIsOn()
        compose.onNodeWithText("Speaker").performClick()
        assertEquals(listOf(AudioMode.Handset), switched)
        compose.onNodeWithText("Earpiece").assertDoesNotExist()
    }

    @Test
    fun theSpeakerKeyTurnsTheSpeakerBackOn() {
        show(pickedUp.copy(mode = AudioMode.Handset))
        compose.onNodeWithText("Speaker").assertIsOff()
        compose.onNodeWithText("Speaker").performClick()
        assertEquals(listOf(AudioMode.Speaker), switched)
    }

    @Test
    fun theSpeakerKeyInChatOnlyTurnsTheSpeakerOn() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly, voiceMode = AudioMode.Handset))
        compose.onNodeWithText("Speaker").assertIsOff()
        compose.onNodeWithText("Speaker").performClick()
        assertEquals(listOf(AudioMode.Speaker), switched)
    }

    @Test
    fun theChatKeyOpensTheChatAndKeepsTheVoiceCall() {
        show(pickedUp)
        compose.onNodeWithText("Chat").assertIsOff()
        compose.onNodeWithText("Chat").performClick()
        assertEquals(listOf(true), chats)
        assertEquals(emptyList(), switched)
    }

    @Test
    fun theChatKeyClosesAnOpenChat() {
        show(pickedUp.copy(chatOpen = true))
        compose.onNodeWithText("Chat").assertIsOn()
        compose.onNodeWithText("Chat").performClick()
        assertEquals(listOf(false), chats)
        assertEquals(emptyList(), switched)
    }

    @Test
    fun anOpenChatDuringAVoiceCallShowsTheTranscriptAndMessageFieldWithTheSpeakerStillOn() {
        show(pickedUp.copy(chatOpen = true))
        compose.onNodeWithText("Otto here!").assertExists()
        compose.onNodeWithText("Message Otto").assertExists()
        compose.onNodeWithText("Speaker").assertIsOn()
        compose.onNodeWithText("Chat").assertIsOn()
    }

    @Test
    fun theChatKeyInAChatOnlyCallGoesBackToTheCarWhenItIsConnected() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly, voiceMode = AudioMode.Handset))
        compose.onNodeWithText("Chat").assertIsOn()
        compose.onNodeWithText("Chat").performClick()
        assertEquals(listOf(AudioMode.Handset), switched)
        assertEquals(emptyList(), chats)
    }

    @Test
    fun aTapOnSpeakerWhileHeldForGoodResumesWithoutTogglingTheSpeaker() {
        show(pickedUp.copy(mode = AudioMode.Handset, hold = HoldCause.Loss))
        compose.onNodeWithText("Speaker").performClick()
        assertEquals(listOf(AudioMode.Handset), switched)
    }

    @Test
    fun aTapOnSpeakerDuringAPhoneCallStillToggles() {
        show(pickedUp.copy(hold = HoldCause.LossTransient))
        compose.onNodeWithText("Speaker").performClick()
        assertEquals(listOf(AudioMode.Handset), switched)
    }

    @Test
    fun theMuteKeyMutes() {
        show(pickedUp)
        compose.onNodeWithText("Mute").assertIsOff()
        compose.onNodeWithText("Mute").performClick()
        assertEquals(listOf(true), mutes)
    }

    @Test
    fun theMuteKeyUnmutes() {
        show(pickedUp.copy(muted = true))
        compose.onNodeWithText("Mute").assertIsOn()
        compose.onNodeWithText("Mute").performClick()
        assertEquals(listOf(false), mutes)
    }

    @Test
    fun anEndedCallCannotSwitchMode() {
        show(pickedUp.copy(call = CallState.Ended))
        compose.onNodeWithText("Speaker").assertIsNotEnabled()
        compose.onNodeWithText("Speaker").performClick()
        compose.onNodeWithText("Mute").assertIsNotEnabled()
        compose.onNodeWithText("Mute").performClick()
        compose.onNodeWithText("Chat").assertIsNotEnabled()
        compose.onNodeWithText("Chat").performClick()
        assertEquals(emptyList(), switched)
        assertEquals(emptyList(), mutes)
        assertEquals(emptyList(), chats)
    }

    @Test
    fun whileATapResumesTheCallSpeakerSaysSo() {
        show(pickedUp.copy(hold = HoldCause.Loss))
        compose.onNodeWithText("Speaker").assert(clickLabel("Resume"))
    }

    @Test
    fun otherwiseSpeakerHasNoResumeLabel() {
        show(pickedUp.copy(hold = HoldCause.LossTransient))
        compose.onNodeWithText("Speaker").assert(clickLabel(null))
    }

    private fun clickLabel(label: String?) = SemanticsMatcher("click label $label") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }
}
