package app.otto.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import app.otto.voice.AccountStop
import app.otto.voice.CallState
import kotlin.test.Test

class CallAccountStopTest : CallScreenRig() {
    @Test
    fun aCallThatRanOutOfVoiceCreditsSaysToTryLaterAndNamesNoVendor() = saysToTryLaterAndNamesNoVendor(AccountStop.CartesiaCredits)

    @Test
    fun aCallThatRanOutOfModelCreditsSaysToTryLaterAndNamesNoVendor() = saysToTryLaterAndNamesNoVendor(AccountStop.BedrockCredits)

    @Test
    fun aCallOverTheModelQuotaSaysToTryLaterAndNamesNoVendor() = saysToTryLaterAndNamesNoVendor(AccountStop.BedrockQuota)

    @Test
    fun aCallWhoseModelKeyIsRefusedSaysToTryLaterAndNamesNoVendor() = saysToTryLaterAndNamesNoVendor(AccountStop.BedrockAccess)

    @Test
    fun aCallWhoseFirstModelIsOutOfCreditsSaysToTryLaterAndNamesNoVendor() = saysToTryLaterAndNamesNoVendor(AccountStop.AnthropicCredits)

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

    private fun saysToTryLaterAndNamesNoVendor(stop: AccountStop) {
        show(pickedUp.copy(call = CallState.Ended, stop = stop))
        compose.onNodeWithText("Otto can't talk right now").assertIsDisplayed()
        compose.onNodeWithText("Try again in a little while.").assertIsDisplayed()
        compose.onNodeWithText("Call ended").assertIsDisplayed()
        for (word in listOf("Cartesia", "Bedrock", "Anthropic", "credits", "AWS")) {
            compose.onNodeWithText(word, substring = true, ignoreCase = true).assertDoesNotExist()
        }
    }
}
