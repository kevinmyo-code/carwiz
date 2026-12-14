package app.otto.ui

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallCar
import app.otto.voice.CallState
import app.otto.voice.GuestCar
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import org.robolectric.annotation.Config

class CallScreenTest : CallScreenRig() {
    @Test
    fun ottoPicksUpWithHisRecordedWords() {
        show(pickedUp)
        compose.onNodeWithText("Otto here!").assertExists()
        compose.onNodeWithText("LISTENING").assertExists()
    }

    @Test
    fun theCarChipOffersAnotherCarDuringACallAboutTheUsersCar() {
        show(pickedUp, carName = "Daily driver")
        compose.onNodeWithText("DAILY DRIVER").assertExists()
        compose.onNodeWithText("Another car").performClick()
        assertEquals(1, anotherCar)
    }

    @Test
    fun aCallAboutAGuestCarNamesNoGarageCarAndOffersNoSecondSwitch() {
        show(pickedUp.copy(car = CallCar.Guest(GuestCar.Unknown)), carName = "Daily driver")
        compose.onNodeWithText("ANOTHER CAR").assertExists()
        compose.onNodeWithText("DAILY DRIVER").assertDoesNotExist()
        compose.onNodeWithText("Another car").assertDoesNotExist()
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
    fun aDroppedCallSaysSoApartFromANormalEnd() {
        show(pickedUp.copy(call = CallState.Dropped))
        compose.onNodeWithText("CALL DROPPED").assertExists()
        compose.onNodeWithText("CALL ENDED").assertDoesNotExist()
        compose.onNodeWithText("Close").performClick()
        assertEquals(1, hungUp)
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
}
