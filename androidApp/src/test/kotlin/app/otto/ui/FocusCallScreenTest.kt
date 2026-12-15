package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallCard
import app.otto.voice.CardDeck
import app.otto.voice.GaugeReading
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test

class FocusCallScreenTest : CallScreenRig() {
    private val catalyst = CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1")
    private val coolant = CallCard.Gauge("coolant temperature", GaugeReading.Read("92", "°C", "88", "96", 0.5))
    private val oneCard = CardDeck.Empty.showing(catalyst)
    private val twoCards = oneCard.showing(coolant)

    @Test
    fun aVoiceCallShowsOttosNewestLineAsACaptionInsteadOfTheTranscript() {
        val lines = listOf(TranscriptLine(Who.User, "Why is the light on?"), TranscriptLine(Who.Otto, "Give me a second. Your car has one code stored."))
        show(pickedUp.copy(transcript = lines))
        compose.onNodeWithText("Your car has one code stored.").assertExists()
        compose.onNodeWithText("Why is the light on?").assertDoesNotExist()
        compose.onNodeWithText("Give me a second.", substring = true).assertDoesNotExist()
    }

    @Test
    fun aCodeCardShowsWhatTheCarReported() {
        show(pickedUp.copy(deck = oneCard))
        compose.onNodeWithText("TROUBLE CODE").assertExists()
        compose.onNodeWithText("From the car").assertExists()
        compose.onNodeWithText("P0420").assertExists()
        compose.onNodeWithText("Catalyst efficiency below threshold, bank 1").assertExists()
        compose.onNodeWithText("SEVERITY").assertDoesNotExist()
        compose.onNodeWithText("KEEP DRIVING").assertDoesNotExist()
    }

    @Test
    fun aNewCardReplacesTheOldOne() {
        var state by mutableStateOf(pickedUp.copy(deck = oneCard))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) } }
        compose.onNodeWithText("P0420").assertExists()
        state = state.copy(deck = twoCards)
        compose.onNodeWithText("COOLANT TEMPERATURE").assertExists()
        compose.onNodeWithText("92").assertExists()
        compose.onNodeWithText("P0420").assertDoesNotExist()
        compose.onNodeWithContentDescription("Live coolant temperature").assertIsSelected()
    }

    @Test
    fun tappingASquareShowsAnEarlierCardUntilTheNextNewCard() {
        var state by mutableStateOf(pickedUp.copy(deck = twoCards))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) } }
        compose.onNodeWithContentDescription("Trouble code P0420").performClick()
        compose.onNodeWithText("P0420").assertExists()
        compose.onNodeWithText("COOLANT TEMPERATURE").assertDoesNotExist()
        state = state.copy(deck = twoCards.copy(cards = listOf(catalyst, coolant.copy(reading = GaugeReading.Read("93", "°C", "88", "96", 0.6)))))
        compose.onNodeWithText("P0420").assertExists()
        state = state.copy(deck = state.deck.showing(CallCard.TroubleCode("P0171", "System too lean, bank 1")))
        compose.onNodeWithText("P0171").assertExists()
        compose.onNodeWithText("P0420").assertDoesNotExist()
    }

    @Test
    fun ottoNamingACodeAlreadyInTheDeckKeepsTheTappedSquare() {
        var state by mutableStateOf(pickedUp.copy(deck = twoCards.showing(CallCard.TroubleCode("P0171", "System too lean, bank 1"))))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) } }
        compose.onNodeWithContentDescription("Live coolant temperature").performClick()
        state = state.copy(deck = state.deck.showing(catalyst))
        compose.onNodeWithText("COOLANT TEMPERATURE").assertExists()
        compose.onNodeWithText("P0420").assertDoesNotExist()
        compose.onNodeWithContentDescription("Live coolant temperature").assertIsSelected()
    }

    @Test
    fun aGaugeCardFollowsTheLiveValue() {
        var state by mutableStateOf(pickedUp.copy(deck = twoCards))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) } }
        state = state.copy(deck = state.deck.copy(cards = listOf(catalyst, coolant.copy(reading = GaugeReading.Read("101", "°C", "88", "101", 1.0)))))
        compose.onNodeWithText("101").assertExists()
        compose.onNodeWithText("High 101 °C").assertExists()
    }

    @Test
    fun aGaugeWithNoReadingSaysSo() {
        show(pickedUp.copy(deck = CardDeck.Empty.showing(coolant.copy(reading = GaugeReading.NotRead))))
        compose.onNodeWithText("Not read").assertExists()
    }

    @Test
    fun chatOnlyShowsOnlyTheTextTranscript() {
        val lines = listOf(TranscriptLine(Who.User, "Why is the light on?"), TranscriptLine(Who.Otto, "Your car has one code stored."))
        show(pickedUp.copy(mode = AudioMode.ChatOnly, transcript = lines, deck = twoCards))
        compose.onNodeWithText("Why is the light on?").assertExists()
        compose.onNodeWithText("Your car has one code stored.").assertExists()
        compose.onNodeWithText("P0420").assertDoesNotExist()
        compose.onNodeWithText("COOLANT TEMPERATURE").assertDoesNotExist()
        compose.onNodeWithContentDescription("Trouble code P0420").assertDoesNotExist()
    }

    @Test
    fun aHiddenCaptionIsNotReadByTalkBack() {
        show(pickedUp.copy(transcript = listOf(TranscriptLine(Who.Otto, "Your car has one code stored."))))
        compose.onNodeWithText("Your car has one code stored.").assertExists()
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText("Your car has one code stored.").assertDoesNotExist()
    }

    @Test
    fun theSquaresScrollToKeepTheShownCardInView() {
        val many = (1..12).fold(CardDeck.Empty) { deck, n -> deck.showing(CallCard.TroubleCode("P03%02d".format(n), "Cylinder $n misfire detected")) }
        show(pickedUp.copy(deck = many))
        compose.onNodeWithContentDescription("Trouble code P0312").assertIsDisplayed().assertIsSelected()
    }

    @Test
    fun theSquaresAreOneSelectableGroup() {
        show(pickedUp.copy(deck = twoCards))
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)).assertExists()
    }

    @Test
    fun aGaugeAfterHangUpSaysTheCallEnded() {
        show(pickedUp.copy(deck = CardDeck.Empty.showing(coolant.copy(reading = GaugeReading.CallEnded))))
        compose.onNodeWithText("Call ended").assertExists()
        compose.onNodeWithText("From the car, each second").assertDoesNotExist()
    }
}
