package app.otto

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DriverAnswer
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.ui.fixedCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
class RepairCardWiringTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val coil = fixedCase(RepairKind.IgnitionCoil, "P0301")
    private val gasket = fixedCase(RepairKind.OilPanGasket, symptom = Symptom.Leak)

    private fun tapped(case: Diagnosis, key: String, toast: String): DiagnosisState {
        val gti = CarId("gti")
        runBlocking { app.graph.garage.update { garage -> garage.add(gti, "GTI").let { it.copy(cars = it.cars.map { car -> car.copy(diagnoses = listOf(case)) }) } } }
        Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.onNodeWithText("Codes").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(key))
        compose.onNodeWithText(key).performClick()
        compose.waitUntil(SAVED_WITHIN) { compose.onAllNodesWithText(toast).fetchSemanticsNodes().size == 1 }
        compose.onNodeWithText(key).assertDoesNotExist()
        return checkNotNull(app.graph.garage.garage.value?.car(gti)).diagnoses.single().state
    }

    private fun assertTapped(worked: RepairWorked, answer: DriverAnswer?) = assertEquals(worked to AnsweredBy.Tap, answer?.let { it.worked to it.by })

    @Test
    fun aYesForACodeWaitsForTheScansAndSaysSo() =
        assertTapped(RepairWorked.Yes, assertIs<DiagnosisState.Fixed>(tapped(coil, "Yes", "Thanks. Otto will check that no code comes back.")).answer)

    @Test
    fun aYesForAProblemWithNoCodeEndsTheCase() =
        assertTapped(RepairWorked.Yes, assertIs<DiagnosisState.Confirmed>(tapped(gasket, "Yes", "Thanks. Otto noted that it worked.")).answer)

    @Test
    fun aNoEndsTheCaseAndOffersAnotherLook() =
        assertTapped(RepairWorked.No, assertIs<DiagnosisState.Failed>(tapped(coil, "No", "Sorry it didn't. Otto can look again on your next call.")).answer)

    @Test
    fun notSureYetKeepsTheCaseOpen() =
        assertTapped(RepairWorked.NotSure, assertIs<DiagnosisState.Fixed>(tapped(coil, "Not sure yet", "Okay. Otto noted that you're not sure yet.")).answer)

    private companion object {
        const val SAVED_WITHIN = 10_000L
    }
}
