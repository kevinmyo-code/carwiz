package app.otto.ui

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ToastTest {
    @get:Rule
    val compose = createComposeRule()

    private var gone = 0

    private fun show() = compose.setContent {
        OttoTheme { Toast("Call saved to Past calls", onGone = { gone++ }) }
    }

    @Test
    fun theToastAnnouncesItselfAsAStatus() {
        show()
        compose.onNodeWithText("Call saved to Past calls").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun theToastGoesAfterTwoPointSixSeconds() {
        compose.mainClock.autoAdvance = false
        show()
        compose.mainClock.advanceTimeBy(2_500)
        assertEquals(0, gone)
        compose.mainClock.advanceTimeBy(200)
        assertEquals(1, gone)
    }
}
