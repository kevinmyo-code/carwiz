package app.otto.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.garage.Fix
import app.otto.garage.FixProof
import app.otto.garage.FixSource
import app.otto.garage.OttosTake
import app.otto.garage.ScanState
import app.otto.garage.TakeStep
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class OttosTakeSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val p0171 = DtcCode.parse("P0171")!!
    private val p0174 = DtcCode.parse("P0174")!!
    private val vacuumFix = Fix(FixSource.Logged(ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 12, 1)), null, EntrySource.App)), RepairKind.VacuumLeak)

    private val asked = mutableListOf<TakeStep>()

    private fun section(take: OttosTake, units: Units = Units.UsCustomary) = compose.setContent { OttoTheme { OttosTakeSection(take, units, onAsk = { asked += it }) } }

    private fun callKeys() = compose.onAllNodesWithContentDescription("Call Otto about this")

    private fun top(text: String): Float = compose.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    @Test
    fun eachStepReadsAsOneLineInTheOrderGiven() {
        section(
            OttosTake.Steps(
                listOf(
                    TakeStep.CodeCameBack(listOf(p0171), RepairKind.VacuumLeak),
                    TakeStep.FixFirst(listOf(p0171, p0174), RepairKind.VacuumLeak, RepairKind.MafSensor),
                    TakeStep.ServiceOverdue(ServiceDue.Overdue(ServiceItem.OilChange, Miles(200), daysOver = 48)),
                ),
            ),
        )
        compose.onNodeWithText("Otto's take").assertExists()
        val cameBack = "P0171 came back after the vacuum leak fix. Call Otto about what's next."
        val fixFirst = "For P0171, P0174, check the vacuum leak first, then the MAF sensor."
        val overdue = "Oil change. Overdue by about 200 mi and 48 days."
        assertTrue(top(cameBack) < top(fixFirst))
        assertTrue(top(fixFirst) < top(overdue))
    }

    @Test
    fun theLowerStepsReadInPlainWords() {
        section(
            OttosTake.Steps(
                listOf(
                    TakeStep.UnexplainedCode(listOf(p0171, p0174)),
                    TakeStep.ConfirmFix(listOf(p0171), fix = null),
                    TakeStep.ServiceSoon(ServiceDue.DueSoon(ServiceItem.TireRotation, Miles(400), daysLeft = 13)),
                ),
            ),
        )
        compose.onNodeWithText("P0171, P0174 are on. Call Otto to find the cause.").assertExists()
        compose.onNodeWithText("Scan in about two weeks to check the fix cleared P0171.").assertExists()
        compose.onNodeWithText("Tire rotation. Due in about 400 mi or 13 days.").assertExists()
    }

    @Test
    fun aDueLineUsesTheUsersUnits() {
        section(OttosTake.Steps(listOf(TakeStep.ServiceSoon(ServiceDue.NotDue(ServiceItem.BrakePads, Miles(1_000), daysLeft = 300)))), Units.Metric)
        compose.onNodeWithText("Brake pad check. Due in about 1,609 km or 10 months.").assertExists()
    }

    @Test
    fun eachStepsCallKeyAsksOttoAboutThatStep() {
        val unexplained = TakeStep.UnexplainedCode(listOf(p0174))
        val oil = TakeStep.ServiceOverdue(ServiceDue.Overdue(ServiceItem.OilChange, Miles(200), daysOver = 48))
        section(OttosTake.Steps(listOf(unexplained, oil)))
        callKeys().assertCountEquals(2)
        compose.onNodeWithText("Tap to call Otto about it").assertExists()
        callKeys()[1].performClick()
        callKeys()[0].performClick()
        assertEquals(listOf<TakeStep>(oil, unexplained), asked)
    }

    @Test
    fun aCarNeverScannedIsAskedForAScan() {
        section(OttosTake.NeedsScan)
        compose.onNodeWithText("Scan the car so Otto can weigh in.").assertExists()
        callKeys().assertCountEquals(0)
        compose.onNodeWithText("Tap to call Otto about it").assertDoesNotExist()
    }

    @Test
    fun aCarWithNothingToDoSaysSo() {
        section(OttosTake.AllClear)
        compose.onNodeWithText("Nothing needs you right now.").assertExists()
        callKeys().assertCountEquals(0)
        compose.onNodeWithText("Tap to call Otto about it").assertDoesNotExist()
    }

    @Test
    fun aCarStillCheckingItselfIsAskedForAnotherScan() {
        section(OttosTake.StillChecking)
        compose.onNodeWithText("Nothing to fix so far. Otto can say more after your next scan.").assertExists()
        callKeys().assertCountEquals(0)
    }

    private fun carScreen(callLive: Boolean) {
        val failed = Diagnosis(Clock.System.now() - 20.days, null, setOf(p0171), listOf(RepairKind.VacuumLeak), DiagnosisState.Failed(vacuumFix, Clock.System.now() - 1.days, setOf(p0171), FixProof.Scan))
        val gti = car("GTI", reads(stored = codes("P0171"))).copy(diagnoses = listOf(failed))
        compose.setContent {
            OttoTheme {
                CarDashboard(
                    car = gti,
                    picked = true,
                    openIssues = listOf("Shakes above 60 mph"),
                    photo = null,
                    photoActions = CarPhotoActions({}, {}, {}, {}),
                    units = Units.UsCustomary,
                    scan = ScanState.Idle,
                    scanActions = ScanActions({}, {}, {}, {}, {}),
                    callLive = callLive,
                    onBack = {},
                    onSwitch = {},
                    onRename = {},
                    vinActions = noVinTyped,
                    sheetActions = noSheetGiven,
                    onMaintenance = {},
                    onCall = {},
                    onAsk = { asked += it },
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
    }

    @Test
    @Config(qualifiers = "w360dp-h1640dp")
    fun theCarScreenShowsTheTakeAboveTheCodesWithWhatOttoRemembers() {
        carScreen(callLive = false)
        val cameBack = "P0171 came back after the vacuum leak fix. Call Otto about what's next."
        assertTrue(top("Otto's take") < top(cameBack))
        assertTrue(top("Still open: Shakes above 60 mph") < compose.onAllNodesWithText("P0171").onFirst().fetchSemanticsNode().positionInRoot.y)
    }

    @Test
    @Config(qualifiers = "w360dp-h1640dp")
    fun theCarScreenOffersACallKeyOnEachStepUntilACallIsLive() {
        carScreen(callLive = false)
        callKeys().assertCountEquals(2)
        callKeys()[0].performClick()
        assertEquals(listOf<TakeStep>(TakeStep.CodeCameBack(listOf(p0171), RepairKind.VacuumLeak)), asked)
    }

    @Test
    @Config(qualifiers = "w360dp-h1640dp")
    fun theCarScreenHidesTheCallKeysWhileACallIsLive() {
        carScreen(callLive = true)
        compose.onNodeWithText("Still open: Shakes above 60 mph").assertExists()
        callKeys().assertCountEquals(0)
        compose.onNodeWithText("Tap to call Otto about it").assertDoesNotExist()
    }
}
