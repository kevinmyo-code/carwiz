package app.otto.ui

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.obd.BmwCode
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaultService
import app.otto.obd.BmwFaults
import app.otto.obd.Reading
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertFailsWith
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BmwCodesTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(bmwEngine: Reading<BmwFaults>?) = compose.setContent {
        OttoTheme {
            CarDashboard(
                car = car("E90", reads().copy(bmwEngine = bmwEngine)),
                picked = true,
                openIssues = emptyList(),
                photo = null,
                photoActions = CarPhotoActions({}, {}, {}, {}),
                units = Units.UsCustomary,
                scan = ScanState.Idle,
                scanActions = ScanActions({}, {}, {}, {}, {}),
                callLive = false,
                onBack = {},
                onSwitch = {},
                onRename = {},
                vinActions = noVinTyped,
                sheetActions = noSheetGiven,
                onMaintenance = {},
                onCall = {},
                onAsk = {},
                onRepairAnswer = { _, _ -> },
                onLiveData = {},
                onCodes = {},
                onHealthHistory = {},
                onShareScan = {},
                onDriveHistory = {},
                onGuides = {},
                onCheck = {},
                onEditDetails = {},
                onOpenCode = {},
            )
        }
    }

    private fun scrollTo(text: String) = compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))

    private fun find(text: String) {
        scrollTo(text)
        compose.onAllNodesWithText(text).onFirst().assertExists()
    }

    private fun read(service: BmwFaultService, vararg faults: Pair<String, Int>): Reading<BmwFaults> =
        Reading.Read(BmwFaults.Read(service, faults.map { (code, status) -> BmwFault(BmwCode.parse(code)!!, status) }))

    @Test
    fun aBulletinCodeShowsItsMeaningAndTheBulletin() {
        show(read(BmwFaultService.Kwp2000, "2A82" to 0x24))
        find("BMW engine codes")
        find("2A82")
        find("Intake VANOS stiff or jammed. From BMW bulletin SI B12 14 12, SI B11 02 08.")
    }

    @Test
    fun aCodeNotInTheListSendsTheOwnerToOtto() {
        show(read(BmwFaultService.Kwp2000, "29E0" to 0x20))
        find("29E0")
        find("A BMW engine code that Otto's list doesn't cover. Ask Otto what it means.")
    }

    @Test
    fun aUdsCodeWhoseTestFailsNowCarriesTheFailingNowChip() {
        show(read(BmwFaultService.Uds, "130108" to 0x09))
        find("130108")
        find("Failing now")
    }

    @Test
    fun aStoredUdsCodeThatIsNotFailingNowHasNoChip() {
        show(read(BmwFaultService.Uds, "130108" to 0x08))
        find("130108")
        compose.onNodeWithText("Failing now").assertDoesNotExist()
    }

    @Test
    fun aReadWithNoFaultsSaysSo() {
        show(read(BmwFaultService.Uds))
        find("No BMW engine codes.")
    }

    @Test
    fun aSilentEngineComputerPointsOlderCarsToABmwCable() {
        show(Reading.Read(BmwFaults.DmeSilent))
        find("The BMW engine computer didn't answer. BMWs built before March 2007 need a BMW cable.")
    }

    @Test
    fun anAdapterThatCannotAddressTheEngineComputerSaysSo() {
        show(Reading.Read(BmwFaults.AdapterCannotAddress))
        find("This adapter can't reach the BMW engine computer.")
    }

    @Test
    fun aGarbledReadAsksForAnotherScan() {
        show(Reading.NotRead.TimedOut)
        find("Could not read the BMW engine codes. Scan again.")
    }

    @Test
    fun aBmwCodeOpensNothing() {
        show(read(BmwFaultService.Uds, "130108" to 0x09))
        find("130108")
        compose.onNode(hasText("130108") and hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun aScanThatDidNotAskTheBmwEngineComputerHasNoBmwBlock() {
        show(null)
        find("Codes")
        assertFailsWith<AssertionError> { scrollTo("BMW engine codes") }
    }
}
