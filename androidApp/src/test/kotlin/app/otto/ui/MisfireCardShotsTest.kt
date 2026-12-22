package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import app.otto.cartools.GarageMisfireMaps
import app.otto.garage.playbook.MisfireCounts
import app.otto.model.CarDetails
import app.otto.model.CodeHistory
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.InLatestScan
import app.otto.model.ScanHistory
import app.otto.obd.CylinderMisfires
import app.otto.obd.DtcCode
import app.otto.theme.OttoColors
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w390dp-h900dp-xhdpi")
class MisfireCardShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val crv = CarDetails("Honda", "CR-V", 2009, Engine.Combustion(2.4, 4), Fuel.Gasoline)
    private val mustang = CarDetails("Ford", "Mustang", 2018, Engine.Combustion(5.0, 8), Fuel.Gasoline)
    private val camry = CarDetails("Toyota", "Camry", 2016, Engine.Combustion(3.5, 6), Fuel.Gasoline)
    private val firstScan = Instant.parse("2026-12-20T15:00:00Z")
    private val secondScan = firstScan + 5.hours

    private fun code(text: String): DtcCode = checkNotNull(DtcCode.parse(text))

    private fun counts(cylinders: Int, misfiring: Pair<Int, Int>) =
        MisfireCounts.Reported((1..cylinders).map { CylinderMisfires(it, thisDrive = if (it == misfiring.first) misfiring.second else 0, lastTenAverage = null) })

    private fun misfire(text: String, car: CarDetails, counts: MisfireCounts): CallCard =
        CallCard.Misfire(checkNotNull(GarageMisfireMaps.of(code(text), car, counts, ScanHistory.ofOneScan(firstScan, listOf(code(text))))))

    private val movedAfterTheSwap: CallCard = CallCard.Misfire(
        checkNotNull(
            GarageMisfireMaps.of(
                code("P0303"),
                crv,
                counts(4, 3 to 96),
                ScanHistory(
                    scans = 2,
                    first = firstScan,
                    last = secondScan,
                    codes = listOf(
                        CodeHistory(code("P0303"), secondScan, secondScan, cameBack = null, InLatestScan.Present),
                        CodeHistory(code("P0302"), firstScan, firstScan, cameBack = null, InLatestScan.NotPresent(secondScan, monitorsReset = true)),
                    ),
                    odometer = null,
                ),
            ),
        ),
    )

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun shot(name: String, card: CallCard, dark: Boolean = false, drawnIn: (OttoColors) -> Color = OttoColors::warning) {
        compose.setContent {
            OttoTheme(dark) {
                Box(Modifier.fillMaxSize().background(OttoTheme.colors.page).padding(OttoSpace.row)) { CallCardView(card) }
            }
        }
        compose.activity.screen("$name-${if (dark) "dark" else "light"}").apply {
            assertShows(palette(dark).card)
            assertShows(drawnIn(palette(dark)))
        }
    }

    @Test
    fun aCrVMisfireInLight() {
        shot("misfire-cr-v", misfire("P0302", crv, counts(4, 2 to 214)))
        compose.onNodeWithText("Swap the coils on 2 and 3").assertIsDisplayed()
        compose.onNodeWithContentDescription("Top view of the engine. Cylinder 2 is misfiring. Misfires this drive: cylinder 1, 0, cylinder 2, 214, cylinder 3, 0, cylinder 4, 0.").assertIsDisplayed()
    }

    @Test fun aCrVMisfireInDark() { shot("misfire-cr-v", misfire("P0302", crv, counts(4, 2 to 214)), dark = true) }

    @Test
    fun aCrVMisfireThatMovedInLight() {
        shot("misfire-cr-v-moved", movedAfterTheSwap)
        compose.onNodeWithText("The misfire moved from 2 to 3").assertIsDisplayed()
    }

    @Test fun aCrVMisfireThatMovedInDark() { shot("misfire-cr-v-moved", movedAfterTheSwap, dark = true) }

    @Test fun aV8MisfireInLight() { shot("misfire-mustang", misfire("P0307", mustang, counts(8, 7 to 88))) }

    @Test
    fun anEngineOttoHasNoLayoutForGetsAPlainRow() {
        shot("misfire-camry", misfire("P0305", camry, MisfireCounts.NotRead))
        compose.onNodeWithText("Numbered in order, not a map of your engine.").assertIsDisplayed()
    }
}
