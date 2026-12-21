package app.otto.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import app.otto.voice.AccountStop
import app.otto.voice.CallState
import kotlin.test.Test

class CallAccountStopTest : CallScreenRig() {
    @Test
    fun aCallCartesiaCannotServeSaysTheVoiceServiceIsOutOfCreditsAndWhereToTopUp() {
        show(pickedUp.copy(call = CallState.Ended, stop = AccountStop.CartesiaCredits))
        compose.onNodeWithText("Otto can't talk right now").assertIsDisplayed()
        compose.onNodeWithText("The voice service (Cartesia) is out of credits. Top up at play.cartesia.ai.").assertIsDisplayed()
        compose.onNodeWithText("Call ended").assertIsDisplayed()
    }

    @Test
    fun aCallBedrockCannotServeNamesTheModelService() {
        show(pickedUp.copy(call = CallState.Ended, stop = AccountStop.BedrockAccess))
        compose.onNodeWithText("The model service (Amazon Bedrock) refused Otto's key. Check model access in the AWS console.").assertIsDisplayed()
    }

    @Test
    fun aCallTheBackendRefusesBecauseOfTheAppSaysWhatToTry() {
        show(pickedUp.copy(call = CallState.Ended, stop = AccountStop.AppUnconfirmed))
        compose.onNodeWithText("Otto can't talk right now").assertIsDisplayed()
        compose.onNodeWithText("Otto couldn't confirm that this copy of the app is genuine. Check your connection, update Otto, and try again.").assertIsDisplayed()
    }

    @Test
    fun aCallThatEndsForAnyOtherReasonShowsNoAccountNotice() {
        show(pickedUp.copy(call = CallState.Ended))
        compose.onNodeWithText("Otto can't talk right now").assertDoesNotExist()
    }
}
