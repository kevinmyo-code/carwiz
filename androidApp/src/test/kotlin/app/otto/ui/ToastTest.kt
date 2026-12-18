package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ToastTest {
    @get:Rule
    val compose = createComposeRule()

    private var gone = 0
    private var shown by mutableIntStateOf(0)

    private fun show(shownFor: Duration = 2_600.milliseconds) = compose.setContent {
        OttoTheme { Toast("Call saved to Past calls", key = shown, shownFor = shownFor, onGone = { gone++ }) }
    }

    @Test
    fun theToastAnnouncesItselfAsAStatus() {
        show()
        compose.onNodeWithText("Call saved to Past calls").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun theToastGoesAfterItsTime() {
        compose.mainClock.autoAdvance = false
        show()
        compose.mainClock.advanceTimeBy(2_500)
        assertEquals(0, gone)
        compose.mainClock.advanceTimeBy(200)
        assertEquals(1, gone)
    }

    @Test
    fun aLongerToastStaysLonger() {
        compose.mainClock.autoAdvance = false
        show(shownFor = 4.seconds)
        compose.mainClock.advanceTimeBy(3_900)
        assertEquals(0, gone)
        compose.mainClock.advanceTimeBy(200)
        assertEquals(1, gone)
    }

    @Test
    fun theSameWordsShownAgainGetTheirFullTime() {
        compose.mainClock.autoAdvance = false
        show()
        compose.mainClock.advanceTimeBy(2_000)
        shown++
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(0, gone)
        compose.mainClock.advanceTimeBy(700)
        assertEquals(1, gone)
    }
}
