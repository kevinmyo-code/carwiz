package app.otto.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CallBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tappingTheBarReturnsToTheCall() {
        var returned = 0
        compose.setContent { OttoTheme { CallBar(onReturn = { returned++ }) } }
        compose.onNodeWithText("On a call with Otto, tap to return").performClick()
        assertEquals(1, returned)
    }
}
