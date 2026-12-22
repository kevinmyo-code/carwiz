package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.BuildSheet
import app.otto.garage.Garage
import app.otto.garage.buildFacts
import app.otto.garage.checkBuildSheet
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class FactoryOptionsShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val truck = builtTruck()
    private val actions = BuildSheetActions(synced = true, { Garage(listOf(truck)).checkBuildSheet(truck.id, it) }, {}, {})
    private val pasted = "S205A Automatic gearbox\n2TB Sport automatic transmission with shift paddles\nS248A Heated steering wheel\nCall us today"

    private fun show(dark: Boolean, content: @Composable () -> Unit) {
        thisPhoneHasACamera()
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    Column(Modifier.fillMaxSize().background(OttoTheme.colors.page).verticalScroll(rememberScrollState()).padding(OttoSpace.row)) { content() }
                }
            }
        }
    }

    private fun block(name: String, sheet: BuildSheet?, dark: Boolean = false) {
        show(dark) {
            BuildSection(checkNotNull(truck.buildFacts()))
            FactoryOptionsSection(sheet, onOpen = {}, Modifier.padding(top = OttoSpace.apart))
        }
        compose.onNodeWithText(if (sheet == null) "Add its build sheet" else "See all 6").performScrollTo().assertIsDisplayed()
        compose.activity.screen(name)
    }

    private fun sheet(name: String, open: OptionsSheet, dark: Boolean = false, before: () -> Unit = {}) {
        show(dark) { FactoryOptionsSheets(open, bmwSheet, actions, onOpen = {}) }
        before()
        compose.waitForIdle()
        compose.activity.screenWithSheet(name)
    }

    private fun paste(text: String) {
        compose.onNode(hasSetTextAction()).performTextReplacement(text)
        compose.onNodeWithText("Find the options").performClick()
    }

    @Test fun noSheetInLight() = block("options-none-light", null)

    @Test fun noSheetInDark() = block("options-none-dark", null, dark = true)

    @Test fun aSavedSheetInLight() = block("options-saved-light", bmwSheet)

    @Test fun aSavedSheetInDark() = block("options-saved-dark", bmwSheet, dark = true)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun aSavedSheetAtTheLargestTextOnASmallPhone() = block("options-saved-large-light", bmwSheet)

    @Test fun givingASheetInLight() = sheet("options-give-light", OptionsSheet.Add)

    @Test fun givingASheetInDark() = sheet("options-give-dark", OptionsSheet.Add, dark = true)

    @Test fun aSheetWithNoOptionsInLight() = sheet("options-give-none-light", OptionsSheet.Add) { paste("$1,200") }

    @Test fun theReviewInLight() = sheet("options-review-light", OptionsSheet.Add) {
        paste(pasted)
        compose.onNodeWithContentDescription("Remove Call us today").assertWidthIsAtLeast(OttoSize.touch).assertHeightIsAtLeast(OttoSize.touch)
    }

    @Test fun theReviewInDark() = sheet("options-review-dark", OptionsSheet.Add, dark = true) { paste(pasted) }

    @Test fun theReviewOfAnotherCarInLight() = sheet("options-review-other-light", OptionsSheet.Add) { paste("VIN 19XFC2F59GE000002\n$pasted") }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun theReviewAtTheLargestTextOnASmallPhone() = sheet("options-review-large-light", OptionsSheet.Add) { paste(pasted) }

    @Test fun theWholeListInLight() = sheet("options-all-light", OptionsSheet.All)

    @Test fun theWholeListInDark() = sheet("options-all-dark", OptionsSheet.All, dark = true)

    @Test fun removingAsksFirstInLight() = sheet("options-remove-light", OptionsSheet.AskToRemove)
}
