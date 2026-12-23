package app.otto

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import app.otto.model.CarId
import app.otto.ui.pastCall
import app.otto.voice.BadCallWhy
import app.otto.voice.CallRating
import app.otto.voice.PastCalls
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CallRatingWiringTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val started = Instant.fromEpochSeconds((Clock.System.now() - 1.hours).epochSeconds)
    private val call = pastCall(started = started).let { it.copy(lines = it.lines + PastLine.Said(Who.User, "Is it safe to drive?", 90.seconds)) }

    @Test
    fun aThumbsDownAndItsReasonOnHomeAreSavedWithTheCall() {
        runBlocking {
            app.graph.garage.update { it.add(CarId("gti"), "GTI") }
            app.graph.callHistory.keep(call)
        }
        Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription("Thumbs down"))
        compose.onNodeWithContentDescription("Thumbs down").performScrollTo().performClick()
        compose.onNodeWithText("Too slow").performScrollTo().performClick()
        compose.onNodeWithText("What went wrong?").assertDoesNotExist()
        assertEquals(listOf<CallRating?>(CallRating.Bad(BadCallWhy.TooSlow)), assertIs<PastCalls.Kept>(app.graph.callHistory.calls.value).calls.map { it.rating })
    }
}
