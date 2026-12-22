package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.BuildSheet
import app.otto.garage.SheetCheck
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FactoryOptionsSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private var removed = 0
    private var open by mutableStateOf<OptionsSheet?>(null)

    private fun show(sheet: BuildSheet?, synced: Boolean = false) = compose.setContent {
        OttoTheme {
            FactoryOptionsSection(sheet, onOpen = { open = it })
            FactoryOptionsSheets(open, sheet, BuildSheetActions(synced, { SheetCheck.Fits }, {}, { removed++ }), onOpen = { open = it })
        }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test
    fun aCarWithoutASheetOffersToAddOne() {
        show(null)
        compose.onNodeWithText("Factory options").assertExists()
        compose.onNodeWithText("The VIN doesn't hold the options.", substring = true).assertExists()
        compose.onNodeWithText("Add its build sheet").performClick()
        compose.onNodeWithText("Paste the option list").assertExists()
    }

    @Test
    fun theFirstFourOptionsShowAndTheRestAreOneTapAway() {
        show(bmwSheet)
        compose.onNode(hasText("Automatic gearbox") and hasText("205")).assertExists()
        compose.onNodeWithText("Parts may have been changed since.", substring = true).assertExists()
        compose.onNodeWithText("Hi-fi speakers").assertDoesNotExist()
        compose.onNodeWithText("See all 6").performClick()
        compose.onNodeWithText("Hi-fi speakers").assertExists()
    }

    @Test
    fun removingTheSheetAsksFirst() {
        show(bmwSheet, synced = true)
        compose.onNodeWithText("See all 6").performClick()
        tap("Remove the build sheet")
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, removed)
        compose.onNodeWithText("See all 6").performClick()
        tap("Remove the build sheet")
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, removed)
    }

    @Test
    fun aShortSheetCanBeRemovedFromTheBlock() {
        show(bmwSheet.copy(options = bmwSheet.options.take(2)))
        compose.onNodeWithText("See all", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Remove the build sheet").performClick()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, removed)
    }
}
