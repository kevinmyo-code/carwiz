package app.otto.ui

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.cartools.leakCheck
import app.otto.model.LeakingFluid
import app.otto.theme.OttoTheme
import app.otto.voice.FluidLeakFacts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LeakCheckScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val picked = mutableListOf<LeakingFluid>()
    private val guides = mutableListOf<String>()
    private val fluids = leakCheck(truck.details)
    private val coolant = fluids.first { it.fluid == LeakingFluid.Coolant }

    private fun showPlaces(places: List<FluidLeakFacts>) = compose.setContent {
        OttoTheme { LeakPlacesScreen("Truck", coolant.copy(places = places), onOpenGuide = { guides += it }, onBack = {}) }
    }

    @Test
    fun everyFluidIsOfferedByNameAndSignsAndAPickNamesIt() {
        compose.setContent { OttoTheme { LeakCheckScreen(fluids, onPick = { picked += it }, onBack = {}) } }
        compose.onNodeWithText("What does the drip look like?").assertExists()
        fluids.forEach {
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(it.name))
            compose.onNode(hasText(it.name) and hasText(it.signs)).performClick()
        }
        assertEquals(LeakingFluid.entries.toList(), picked)
    }

    @Test
    fun thePlacesComeAfterTheWarningAndOneWithAGuideOpensIt() {
        showPlaces(listOf(FluidLeakFacts("water pump", LeakingFluid.Coolant, "A crusty trail below the pulley.", "pump-guide"), FluidLeakFacts("radiator", LeakingFluid.Coolant, "Wet fins at the seam.", null)))
        compose.onNodeWithText(coolant.warning).assertExists()
        compose.onNodeWithText("Water pump").assertExists()
        compose.onNodeWithText("Wet fins at the seam.").assertExists()
        compose.onNodeWithText("Open the repair guide").performClick()
        assertEquals(listOf("pump-guide"), guides)
    }

    @Test
    fun aFluidWithNoCheckedPlacesSaysSoAndStillWarns() {
        showPlaces(emptyList())
        compose.onNodeWithText(coolant.warning).assertExists()
        compose.onNodeWithText("Otto has no checked spots for this fluid on this car.").assertExists()
    }
}
