package app.otto.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.GarageProblem
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GarageProblemsTest {
    @get:Rule
    val compose = createComposeRule()

    private var dismissed = 0

    private fun show(problems: List<GarageProblem>) = compose.setContent {
        OttoTheme { GarageProblemsSheet(problems, onDismiss = { dismissed++ }) }
    }

    @Test
    fun unreadableGarageSaysItStartedEmptyAndKeptTheOldFile() {
        show(listOf(GarageProblem.Unreadable))
        compose.onNodeWithText("Otto could not read all of your saved garage").assertExists()
        compose.onNodeWithText(
            "The garage file on this phone could not be read, so Otto started an empty garage. Otto kept a copy of the old file.",
        ).assertExists()
        compose.onNodeWithText("Close").performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun vinThatCouldNotBeReadNamesTheCarAndTheText() {
        show(listOf(GarageProblem.VinNotRead("Mum's car", "NOT-A-VIN")))
        compose.onNodeWithText(
            "The VIN saved for Mum's car, NOT-A-VIN, is not a valid VIN, so Otto left it out. Otto kept a copy of the old file.",
        ).assertExists()
    }

    @Test
    fun detailsThatCouldNotBeReadNameTheCarAndTheText() {
        show(listOf(GarageProblem.DetailsNotRead("Mum's car", "\"lots\"")))
        compose.onNodeWithText(
            "Otto could not read the details saved for Mum's car, so it left them out: \"lots\". Otto kept a copy of the old file.",
        ).assertExists()
    }
}
