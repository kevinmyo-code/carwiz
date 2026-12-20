package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import app.otto.voice.AdapterPicks
import app.otto.voice.AudioMode
import app.otto.voice.CallCard
import app.otto.voice.CardDeck
import app.otto.voice.FrameValue
import app.otto.voice.GaugeReading
import app.otto.voice.Measured
import app.otto.voice.StoredFrame
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class FocusCallScreenTest : CallScreenRig() {
    private val catalyst = CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1")
    private val coolant = CallCard.Gauge("coolant temperature", GaugeReading.Read("92", "°C", "88", "96", 0.5))
    private val oneCard = CardDeck.Empty.showing(catalyst)
    private val twoCards = oneCard.showing(coolant)

    @Test
    fun aVoiceCallShowsNoWordsFromTheCall() {
        val lines = listOf(TranscriptLine(Who.User, "Why is the light on?"), TranscriptLine(Who.Otto, "Give me a second. Your car has one code stored."))
        show(pickedUp.copy(transcript = lines))
        compose.onNodeWithText("Your car has one code stored.", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Why is the light on?").assertDoesNotExist()
    }

    @Test
    fun aCodeCardShowsWhatTheCarReported() {
        show(pickedUp.copy(deck = oneCard))
        compose.onNodeWithText("Trouble code").assertExists()
        compose.onNodeWithText("From the car").assertExists()
        compose.onNodeWithText("P0420").assertExists()
        compose.onNodeWithText("Catalyst efficiency below threshold, bank 1").assertExists()
        compose.onNodeWithText("Severity").assertDoesNotExist()
        compose.onNodeWithText("Keep driving").assertDoesNotExist()
    }

    @Test
    fun aServiceHistoryCardShowsTheLogInTheUsersUnits() {
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-11-02")), Miles(41_000), EntrySource.Call)
        show(pickedUp.copy(deck = CardDeck.Empty.showing(CallCard.ServiceHistory(listOf(oil), Units.Metric))))
        compose.onNodeWithText("Service history").assertExists()
        compose.onNodeWithText("From your log").assertExists()
        compose.onNodeWithText("Oil change").assertExists()
        compose.onNodeWithText("65,983 km").assertExists()
        compose.onNodeWithContentDescription("Service history").assertIsSelected()
    }

    @Test
    fun aServiceHistoryWithNothingLoggedSaysSo() {
        show(pickedUp.copy(deck = CardDeck.Empty.showing(CallCard.ServiceHistory(emptyList(), Units.UsCustomary))))
        compose.onNodeWithText("Nothing logged yet.").assertExists()
    }

    @Test
    fun aFreezeFrameCardShowsEachValueTheCarSaved() {
        val frame = StoredFrame.Frame(
            "P0301",
            "Cylinder 1 misfire detected",
            listOf(FrameValue("engine speed", "rpm", 0, Measured.Value(1726.0)), FrameValue("vehicle speed", "mph", 0, Measured.Failed("no data"))),
            emptyList(),
        )
        show(pickedUp.copy(deck = CardDeck.Empty.showing(CallCard.FreezeFrame(frame))))
        compose.onNodeWithText("Freeze frame").assertExists()
        compose.onNodeWithText("Cylinder 1 misfire detected").assertExists()
        compose.onNodeWithText("Engine speed").assertExists()
        compose.onNodeWithText("1726 rpm").assertExists()
        compose.onNodeWithText("Not read").assertExists()
        compose.onNodeWithContentDescription("Freeze frame P0301").assertIsSelected()
    }

    @Test
    fun anAdapterCardShowsThePickAndOpensItsAmazonListing() {
        show(pickedUp.copy(deck = CardDeck.Empty.showing(CallCard.Adapter(AdapterPicks.proposed.first()))))
        compose.onNodeWithText("Adapter").assertExists()
        compose.onNodeWithText("Works with Otto").assertExists()
        compose.onNodeWithText("OBDLink CX").assertExists()
        compose.onNodeWithText("About $80").assertExists()
        compose.onNodeWithText("Can stay plugged in for weeks").assertExists()
        compose.onNodeWithContentDescription("Adapter OBDLink CX").assertIsSelected()
        compose.onNodeWithText("View on Amazon").performClick()
        assertEquals(listOf("https://www.amazon.com/dp/B08NFLL3NT"), openedLinks)
    }

    @Test
    fun aNewCardReplacesTheOldOne() {
        var state by mutableStateOf(pickedUp.copy(deck = oneCard))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) } }
        compose.onNodeWithText("P0420").assertExists()
        state = state.copy(deck = twoCards)
        compose.onNodeWithText("Coolant temperature").assertExists()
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
        compose.onNodeWithText("Coolant temperature").assertDoesNotExist()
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
        compose.onNodeWithText("Coolant temperature").assertExists()
        compose.onNodeWithText("P0420").assertDoesNotExist()
        compose.onNodeWithContentDescription("Live coolant temperature").assertIsSelected()
    }

    @Test
    fun swipingTheStageMovesBetweenCards() {
        show(pickedUp.copy(deck = twoCards))
        stageShowing("Coolant temperature").performTouchInput { swipeRight() }
        compose.onNodeWithText("P0420").assertExists()
        compose.onNodeWithText("Coolant temperature").assertDoesNotExist()
        compose.onNodeWithContentDescription("Trouble code P0420").assertIsSelected()
        stageShowing("P0420").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Coolant temperature").assertExists()
        compose.onNodeWithText("P0420").assertDoesNotExist()
        compose.onNodeWithContentDescription("Live coolant temperature").assertIsSelected()
    }

    @Test
    fun ottoNamingACodeAgainShowsItWhenNoCardWasPicked() {
        var state by mutableStateOf(pickedUp.copy(deck = twoCards))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) } }
        state = state.copy(deck = state.deck.showing(catalyst))
        compose.onNodeWithText("P0420").assertExists()
        compose.onNodeWithText("Coolant temperature").assertDoesNotExist()
        compose.onNodeWithContentDescription("Trouble code P0420").assertIsSelected()
    }

    @Test
    fun ottoNamingACodeAfterASwipeKeepsTheSwipedCard() {
        var state by mutableStateOf(pickedUp.copy(deck = twoCards.showing(CallCard.TroubleCode("P0171", "System too lean, bank 1"))))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) } }
        stageShowing("P0171").performTouchInput { swipeRight() }
        state = state.copy(deck = state.deck.showing(catalyst))
        compose.onNodeWithText("Coolant temperature").assertExists()
        compose.onNodeWithText("P0420").assertDoesNotExist()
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
        compose.onNodeWithText("Coolant temperature").assertDoesNotExist()
        compose.onNodeWithContentDescription("Trouble code P0420").assertDoesNotExist()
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

    private fun stageShowing(text: String) = compose.onNode(hasScrollToIndexAction() and hasAnyDescendant(hasText(text)))
}
