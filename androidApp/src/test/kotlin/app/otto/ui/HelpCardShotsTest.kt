package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.cartools.GarageLeakMaps
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.theme.OttoColors
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.Amount
import app.otto.voice.CallCard
import app.otto.voice.GuidedTest
import app.otto.voice.TestRun
import app.otto.voice.TestStep
import app.otto.voice.WebPage
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w360dp-h1500dp-xhdpi")
class HelpCardShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val idle = TestStep.Idle(belowRpm = 1000, seconds = 10)
    private val hold = TestStep.ParkedRev(fromRpm = 2200, toRpm = 2800, seconds = 10)
    private val fuelTrims = CallCard.GuidedTest(
        "P0171",
        GuidedTest("fuel trims at idle and at a parked rpm hold", listOf(TestStep.WarmUp(Amount(158.0, "°F", 0)), idle, hold), TestRun.StepsLeft(listOf(hold))),
    )
    private val n52 = CallCard.LeakHunt(GarageLeakMaps.of(CarDetails("BMW", "328i", 2010, Engine.Combustion(3.0, 6), Fuel.Gasoline)))
    private val ecoBoost = CallCard.LeakHunt(
        GarageLeakMaps.of(CarDetails("Ford", "F-150", 2019, Engine.Combustion(3.5, 6, induction = Induction.Turbocharged), Fuel.Gasoline)),
    )

    private val pages = CallCard.WebPages(
        listOf(WebPage("Rough idle when cold", "https://www.example.com/rough-idle"), WebPage("Cold start shake on a 2.0 engine that a new coil did not fix", "https://forum.example.org/t/1")),
    )

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun shot(name: String, card: CallCard, dark: Boolean, drawnIn: (OttoColors) -> Color) {
        compose.setContent {
            OttoTheme(dark) {
                Box(Modifier.fillMaxSize().background(OttoTheme.colors.page).padding(OttoSpace.row)) { CallCardView(card) }
            }
        }
        compose.activity.screen("$name-${if (dark) "dark" else "light"}").apply {
            assertCorner(palette(dark).page)
            assertShows(palette(dark).card)
            assertShows(palette(dark).ink)
            assertShows(drawnIn(palette(dark)))
        }
    }

    @Test fun fuelTrimTestInLight() { shot("guided-test-fuel-trims", fuelTrims, dark = false, OttoColors::segmentOff) }

    @Test fun fuelTrimTestInDark() { shot("guided-test-fuel-trims", fuelTrims, dark = true, OttoColors::segmentOff) }

    @Test fun n52LeaksInLight() { shot("leak-hunt-bmw-n52", n52, dark = false, OttoColors::sunk) }

    @Test fun n52LeaksInDark() { shot("leak-hunt-bmw-n52", n52, dark = true, OttoColors::sunk) }

    @Test fun ecoBoostLeaksInLight() { shot("leak-hunt-ford-ecoboost", ecoBoost, dark = false, OttoColors::sunk) }

    @Test fun ecoBoostLeaksInDark() { shot("leak-hunt-ford-ecoboost", ecoBoost, dark = true, OttoColors::sunk) }

    @Test fun webPagesInLight() { shot("web-pages", pages, dark = false, OttoColors::muted) }

    @Test fun webPagesInDark() { shot("web-pages", pages, dark = true, OttoColors::muted) }
}
