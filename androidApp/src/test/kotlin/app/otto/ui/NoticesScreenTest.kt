package app.otto.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NoticesScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var backs = 0

    private fun show() = compose.setContent { OttoTheme { NoticesScreen(onBack = { backs++ }) } }

    @Test
    fun theMakerCodeMeaningsNameTheirSourceAndShowItsLicense() {
        show()
        compose.onNodeWithText("The maker code meanings come from dtc-database (github.com/Wal33D/dtc-database), under this license.").assertExists()
        compose.onNodeWithText("Copyright (c) 2024 Wal33D (Waleed Judah)").performScrollTo().assertExists()
        compose.onNodeWithText("THE SOFTWARE IS PROVIDED \"AS IS\"", substring = true).performScrollTo().assertExists()
    }

    @Test
    fun backLeavesTheScreen() {
        show()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }
}
