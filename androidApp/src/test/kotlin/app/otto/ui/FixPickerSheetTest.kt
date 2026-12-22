package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.garage.FixFor
import app.otto.garage.LogbookFormRead
import app.otto.garage.SavedCar
import app.otto.model.RepairKind
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp-xhdpi")
class FixPickerSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val p0171 = DtcCode.parse("P0171")!!
    private val lean = Diagnosis(
        Clock.System.now(),
        null,
        setOf(p0171),
        listOf(RepairKind.VacuumLeak, RepairKind.MafSensor, RepairKind.FrontOxygenSensor),
        DiagnosisState.Open,
    )
    private val diagnosed = car("Daily driver").copy(diagnoses = listOf(lean))
    private val logged = mutableListOf<LogbookFormRead.Ready>()

    private fun openSheet(car: SavedCar, dark: Boolean = false) = openSheet({ car }, dark)

    private fun openSheet(car: () -> SavedCar, dark: Boolean = false) {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    LogbookScreen(car(), Units.UsCustomary, onLog = { logged += it }, onOpen = {}, onShare = {}, onBack = {}, Modifier.fillMaxSize().background(OttoTheme.colors.page))
                }
            }
        }
        compose.onNodeWithText("Add a logbook entry").performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun pickFrontOxygenSensor() {
        compose.onNodeWithText("P0171").performClick()
        compose.onNodeWithText("Front oxygen sensor").performClick()
        compose.waitForIdle()
    }

    @Test
    fun aCarWithNoOpenDiagnosisGetsNoProblemPicker() {
        openSheet(car("Daily driver"))
        assertEquals(0, compose.onAllNodesWithText("For which problem?").fetchSemanticsNodes().size)
    }

    @Test
    fun theRankedRepairsShowOnlyOnceAProblemIsPicked() {
        openSheet(diagnosed)
        compose.onNodeWithText("For which problem?").assertExists()
        assertEquals(0, compose.onAllNodesWithText("What fixed it?").fetchSemanticsNodes().size)
        compose.onNodeWithText("P0171").performClick()
        listOf("Vacuum leak", "MAF sensor", "Front oxygen sensor", "Something else").forEach { compose.onNodeWithText(it).assertExists() }
    }

    @Test
    fun savingWithAProblemAndARepairLinksTheEntry() {
        openSheet(diagnosed)
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Replaced the front O2 sensor")
        compose.onNodeWithText("P0171").performClick()
        compose.onNodeWithText("Save to logbook").assertIsNotEnabled()
        compose.onNodeWithText("Front oxygen sensor").performClick()
        compose.onNodeWithText("Save to logbook").assertIsEnabled().performClick()
        assertEquals(listOf(FixFor(p0171, RepairKind.FrontOxygenSensor)), logged.map { it.fix })
    }

    @Test
    fun theChosenProblemStaysChosenWhenAnotherPhonesProblemTakesItsPlace() {
        var shown by mutableStateOf(diagnosed)
        openSheet({ shown })
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Replaced the front O2 sensor")
        pickFrontOxygenSensor()
        val misfire = lean.copy(call = lean.call - 1.days, codes = setOf(DtcCode.parse("P0301")!!), kinds = listOf(RepairKind.SparkPlugs, RepairKind.IgnitionCoil, RepairKind.FuelInjector))
        val reranked = lean.copy(kinds = lean.kinds.reversed())
        shown = diagnosed.copy(diagnoses = listOf(misfire, reranked))
        compose.waitForIdle()
        compose.onNodeWithText("Save to logbook").assertIsEnabled().performClick()
        assertEquals(listOf(FixFor(p0171, RepairKind.FrontOxygenSensor)), logged.map { it.fix })
    }

    private fun shot(dark: Boolean) {
        openSheet(diagnosed, dark)
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Replaced the front O2 sensor")
        pickFrontOxygenSensor()
        val palette = if (dark) OttoColors.Dark else OttoColors.Light
        compose.activity.screenWithSheet("e5-logbook-fix-${if (dark) "dark" else "light"}").apply {
            assertShows(palette.sunk)
            assertShows(palette.ink)
        }
    }

    @Test fun pickedFixInLight() { shot(dark = false) }

    @Test fun pickedFixInDark() { shot(dark = true) }
}
