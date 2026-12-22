package app.otto.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.SavedCar
import app.otto.model.DistanceCount
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.obd.Reading
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareScanScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val made = mutableListOf<PrintedScan>()
    private var outcome = PdfOutcome.Shared

    private fun show(car: SavedCar = scanToShare) = compose.setContent {
        OttoTheme { ShareScanScreen(car, Units.UsCustomary, onMakePdf = { made += it; outcome }, onBack = {}) }
    }

    private fun flip(name: String) = compose.onNodeWithText(name).performScrollTo().performClick()

    private fun seen(text: String) = compose.onNodeWithText(text, substring = true).performScrollTo().assertExists()

    private fun unseen(text: String) = compose.onNodeWithText(text, substring = true).assertDoesNotExist()

    private fun printed(): PrintedScan {
        compose.onNodeWithText("Make PDF").performClick()
        compose.waitForIdle()
        return made.last()
    }

    private val PrintedScan.rows: List<PrintedScanRow> get() = sections.flatMap { it.rows }

    @Test
    fun theMechanicSeesTheCodesTheFrameAndTheMonitors() {
        show()
        seen("2018 Toyota Corolla")
        seen("93,342 mi, read from the car")
        seen("Stored, Permanent")
        seen("Freeze frame for P0301")
        seen("Readiness monitors")
        val rows = printed().rows
        assertTrue(PrintedScanRow.Reading("Check engine light", "On") in rows)
        assertTrue(PrintedScanRow.Reading("Engine speed", "1840 rpm") in rows, "$rows")
        assertTrue(PrintedScanRow.Reading("Catalyst", "Not ready") in rows)
    }

    @Test
    fun estimatedMileageIsPrintedAsAnEstimate() {
        val told = OdometerReading(Miles(50_500), Instant.parse("2026-12-10T15:00:00Z"), OdometerSource.Told)
        val driven = OdometerReadings.of(told)
            .counting(DistanceCount(1_000, told.at + 1.hours))
            .counting(DistanceCount(1_322, told.at + 9.days))
        show(scanToShare.copy(odometers = driven))
        seen("About 50,700 mi, estimated Dec 19, 2026")
    }

    @Test
    fun aFrameValueThatDidNotReadSaysSo() {
        show()
        assertTrue(PrintedScanRow.Reading("Intake air temperature", "Not read") in printed().rows)
    }

    @Test
    fun theVinAndTheGuessShowOnlyAfterTheirSwitches() {
        show()
        seen("VIN not shown")
        unseen("2T1BURHE0JC000001")
        unseen("Most likely first")
        flip("VIN")
        flip("Otto's guess")
        seen("VIN 2T1BURHE0JC000001")
        seen("Otto's guess, not from the car")
        seen("Most likely first: ignition coil, spark plugs")
    }

    @Test
    fun aCarOttoHasNoGuessForHasNoGuessSwitch() {
        show(scanToShare.copy(diagnoses = emptyList()))
        unseen("Otto's guess")
    }

    @Test
    fun pendingCodesThatDidNotReadAreNamedInsteadOfNoCodes() {
        show(car("GTI", reads().copy(pending = Reading.NotRead.TimedOut)))
        seen("The pending codes did not read.")
        unseen("No codes.")
    }

    @Test
    fun aMakerCodeOttoCannotNameDoesNotTellTheMechanicToAskOtto() {
        show(car("GTI", reads(stored = codes("P1999"))))
        seen("Maker-specific code")
        unseen("Ask Otto")
    }

    @Test
    fun aPdfThatFailsSaysSo() {
        outcome = PdfOutcome.Failed
        show()
        printed()
        compose.onNodeWithText("Could not make the PDF. Try again.").assertExists()
    }

    @Test
    fun aCarWithNoScanHasNothingToMake() {
        show(car("GTI"))
        compose.onNodeWithText("Make PDF").assertIsNotEnabled()
        assertEquals(emptyList(), made)
    }
}
