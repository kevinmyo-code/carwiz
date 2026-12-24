package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallCard
import app.otto.voice.CardDeck
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.WebPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WebPagesCardTest : CallScreenRig() {
    private val pages = CallCard.WebPages(listOf(WebPage("Rough idle when cold", "https://www.magazine.example/a"), WebPage("Cold start shake", "https://forum.example.org/t/1")))
    private val deck = CardDeck.Empty.showing(pages)

    @Test
    fun theCardListsEachPageWithItsSiteAndATapOpensIt() {
        show(pickedUp.copy(deck = deck))
        compose.onNodeWithText("Pages Otto used").assertExists()
        compose.onNodeWithText("From the web").assertExists()
        compose.onNodeWithText("magazine.example").assertExists()
        compose.onNodeWithContentDescription("Pages Otto used").assertIsSelected()
        compose.onNodeWithText("Cold start shake").performClick()
        assertEquals(listOf("https://forum.example.org/t/1"), openedLinks)
    }

    @Test
    fun chatOnlyShowsThePagesInTheChatWithTheirLinks() {
        show(pickedUp.copy(mode = AudioMode.ChatOnly, deck = deck))
        compose.onNodeWithText("Rough idle when cold").assertIsDisplayed().performClick()
        assertEquals(listOf("https://www.magazine.example/a"), openedLinks)
    }

    @Test
    fun aLineSaidAfterThePagesCameSitsUnderThem() {
        var state by mutableStateOf(pickedUp.copy(mode = AudioMode.ChatOnly))
        compose.setContent { OttoTheme { CallScreen(state, onType = {}, onSwitch = {}, onHangUp = {}) } }
        state = state.copy(deck = deck)
        compose.waitForIdle()
        state = state.copy(transcript = state.transcript + TranscriptLine(Who.Otto, "I would test the purge valve."))
        val card = compose.onNodeWithText("Cold start shake").getUnclippedBoundsInRoot()
        assertTrue(card.bottom <= compose.onNodeWithText("I would test the purge valve.").getUnclippedBoundsInRoot().top)
    }
}
