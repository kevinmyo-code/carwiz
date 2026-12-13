package app.otto.ui

import android.graphics.Bitmap
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.HoldCause
import app.otto.voice.MicAccess
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
class CallScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val pickedUp = CallScreenState(CallState.Listening, listOf(TranscriptLine(Who.Otto, "Otto here!")), AudioMode.Speaker, length = { Duration.ZERO })
    private val typed = mutableListOf<String>()
    private val switched = mutableListOf<AudioMode>()
    private val mutes = mutableListOf<Boolean>()
    private var hungUp = 0
    private var openedSettings = 0

    private fun show(
        state: CallScreenState,
        mic: MicAccess = MicAccess.Allowed,
        demoVoice: Boolean = false,
        notificationsOff: Boolean = false,
    ) = compose.setContent {
        OttoTheme {
            CallScreen(
                state = state,
                demoVoice = demoVoice,
                onType = { typed += it },
                onSwitch = { switched += it },
                onHangUp = { hungUp++ },
                onMute = { mutes += it },
                mic = mic,
                notificationsOff = notificationsOff,
                onOpenAppSettings = { openedSettings++ },
                photoButton = { Text("Photo slot") },
            )
        }
    }

    @Test
    fun ottoPicksUpWithHisRecordedWords() {
        show(pickedUp)
        compose.onNodeWithText("Otto here!").assertExists()
        compose.onNodeWithText("LISTENING").assertExists()
    }

    @Test
    fun aBuildWithNoVoiceKeyMarksTheCallAsDemoVoice() {
        show(pickedUp, demoVoice = true)
        compose.onNodeWithText("DEMO VOICE", substring = true).assertExists()
    }

    @Test
    fun aRealVoiceCallShowsNoDemoMarker() {
        show(pickedUp)
        compose.onNodeWithText("DEMO VOICE", substring = true).assertDoesNotExist()
    }

    @Test
    fun theTranscriptShowsTheUsersWordsAndOttosReplyAsTheyArrive() {
        var state by mutableStateOf(pickedUp)
        compose.setContent {
            OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) }
        }
        state = state.copy(
            call = CallState.Speaking,
            transcript = state.transcript + TranscriptLine(Who.User, "Any codes?") + TranscriptLine(Who.Otto, "The GTI has 1 code."),
        )
        compose.onNodeWithText("Any codes?").assertExists()
        compose.onNodeWithText("The GTI has 1 code.").assertExists()
        compose.onNodeWithText("TALKING").assertExists()
    }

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
    fun theChatOnlyKeyTurnsChatOnlyOn() {
        show(pickedUp)
        compose.onNodeWithText("Chat only").assertIsOff()
        compose.onNodeWithText("Chat only").performClick()
        assertEquals(listOf(AudioMode.ChatOnly), switched)
    }

    @Test
    fun theChatOnlyKeyTurnedOffGoesBackToTheCarWhenItIsConnected() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly, voiceMode = AudioMode.Handset))
        compose.onNodeWithText("Chat only").performClick()
        assertEquals(listOf(AudioMode.Handset), switched)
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
    fun chatOnlyLetsTheUserTypeToOtto() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly))
        compose.onNodeWithText("Chat only").assertIsOn()
        compose.onNodeWithText("Message Otto").performTextInput("Is it safe to drive? ")
        compose.onNodeWithContentDescription("Send").performClick()
        assertEquals(listOf("Is it safe to drive?"), typed)
        compose.onNodeWithText("Is it safe to drive? ").assertDoesNotExist()
        compose.onNodeWithText("Message Otto").assertExists()
    }

    @Test
    fun aVoiceModeHasNoTypingField() {
        show(pickedUp)
        compose.onNodeWithText("Message Otto").assertDoesNotExist()
    }

    @Test
    fun hangingUpEndsTheCall() {
        show(pickedUp)
        compose.onNodeWithText("Hang up").performClick()
        assertEquals(1, hungUp)
    }

    @Test
    fun anEndedCallSaysSoAndCloses() {
        show(pickedUp.copy(call = CallState.Ended))
        compose.onNodeWithText("CALL ENDED").assertExists()
        compose.onNodeWithText("Close").performClick()
        assertEquals(1, hungUp)
    }

    @Test
    fun anEndedCallCannotSwitchMode() {
        show(pickedUp.copy(call = CallState.Ended))
        compose.onNodeWithText("Speaker").assertIsNotEnabled()
        compose.onNodeWithText("Speaker").performClick()
        compose.onNodeWithText("Mute").assertIsNotEnabled()
        compose.onNodeWithText("Mute").performClick()
        assertEquals(emptyList(), switched)
        assertEquals(emptyList(), mutes)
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

    @Test
    fun aDroppedCallSaysSoApartFromANormalEnd() {
        show(pickedUp.copy(call = CallState.Dropped))
        compose.onNodeWithText("CALL DROPPED").assertExists()
        compose.onNodeWithText("CALL ENDED").assertDoesNotExist()
        compose.onNodeWithText("Close").performClick()
        assertEquals(1, hungUp)
    }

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
    fun thePhotoButtonHasItsPlace() {
        show(pickedUp)
        compose.onNodeWithText("Photo slot").assertExists()
    }

    @Test
    fun aPhotoTheUserSentShowsInTheTranscript() {
        show(pickedUp.copy(transcript = pickedUp.transcript + TranscriptLine(Who.User, "", aPhoto())))
        compose.onNodeWithText(PHOTO_SENT).assertExists()
    }

    @Test
    fun aPhotoScrolledOutOfViewAndBackIsDecodedOnlyOnce() {
        val photo = aPhoto()
        var decodes = 0
        val thumbnails = Thumbnails {
            decodes++
            Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).asImageBitmap()
        }
        var state by mutableStateOf(pickedUp.copy(transcript = listOf(TranscriptLine(Who.User, "", photo))))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}, thumbnails = thumbnails) } }
        compose.waitUntil { thumbnails.cached(photo) != null }
        state = state.copy(transcript = state.transcript + List(40) { TranscriptLine(Who.Otto, "Line $it") })
        compose.onNodeWithText(PHOTO_SENT).assertDoesNotExist()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        compose.onNodeWithText(PHOTO_SENT).assertExists()
        assertEquals(1, decodes)
    }

    @Test
    fun inALongCallTheNoticesStayInView() {
        val long = List(20) { TranscriptLine(if (it % 2 == 0) Who.Otto else Who.User, "Line $it about the catalyst.") }
        show(pickedUp.copy(transcript = long, mode = AudioMode.ChatOnly, photoTrouble = PhotoTrouble.Unreadable), mic = MicAccess.InSettings)
        compose.onNodeWithText("Line 19 about the catalyst.").assertIsDisplayed()
        compose.onNodeWithText("Otto could not open that photo", substring = true).assertIsDisplayed()
        compose.onNodeWithText("App settings").assertIsDisplayed()
    }

    @Test
    fun eachPhotoTroubleSaysWhatWentWrong() {
        var trouble by mutableStateOf(PhotoTrouble.Unreadable)
        compose.setContent { OttoTheme { CallScreen(pickedUp.copy(photoTrouble = trouble), onType = {}, onSwitch = {}, onHangUp = {}) } }
        compose.onNodeWithText("Otto could not open that photo", substring = true).assertExists()
        trouble = PhotoTrouble.CallOver
        compose.onNodeWithText("The call ended before the photo reached Otto", substring = true).assertExists()
        trouble = PhotoTrouble.NoPhotoApp
        compose.onNodeWithText("No app on this phone can do that", substring = true).assertExists()
    }

    @Test
    fun anEndedCallOffersNoPhoto() {
        show(pickedUp.copy(call = CallState.Ended))
        compose.onNodeWithText("Photo slot").assertDoesNotExist()
    }

    private fun aPhoto(): Photo {
        val out = ByteArrayOutputStream()
        Bitmap.createBitmap(8, 6, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, out)
        return Photo(out.toByteArray(), PhotoType.Jpeg)
    }

    private companion object {
        const val MIC_OFF = "Speaker needs the microphone"
        const val NOTIFICATIONS_OFF = "Notifications are off"
        const val PHOTO_SENT = "Photo sent to Otto"
    }
}
