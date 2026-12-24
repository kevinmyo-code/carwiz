package app.otto.ui

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.otto.garage.buildFacts
import app.otto.model.Build
import app.otto.model.Gearbox
import app.otto.model.Transmission
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BuildSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(build: Build) = compose.setContent { OttoTheme { BuildSection(checkNotNull(builtTruck(build).buildFacts())) } }

    private fun assertRow(label: String, value: String) = compose.onNode(hasText(label) and hasText(value)).assertExists()

    @Test
    fun eachFactoryDetailHasARowAndTheMissingGearboxSaysSo() {
        show(factoryBuild)
        assertRow("Assembly", "Dearborn, Michigan")
        assertRow("Engine", "3.5 L turbo V6")
        assertRow("Power", "365 hp when new")
        assertRow("Drive", "Four-wheel drive")
        assertRow("Cab", "Crew cab")
        assertRow("Gearbox", "Not in the VIN")
    }

    @Test
    fun aDetailTheVinDidNotGiveHasNoRow() {
        show(Build(transmission = Transmission(Gearbox.Automatic, 6)))
        assertRow("Gearbox", "Automatic, 6-speed")
        listOf("Assembly", "Power", "Drive", "Cab").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }
}
