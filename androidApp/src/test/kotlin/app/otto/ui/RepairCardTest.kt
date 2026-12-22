package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.RepairTap
import app.otto.model.RepairKind
import app.otto.model.RepairWork
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RepairCardTest {
    @get:Rule
    val compose = createComposeRule()

    private val answers = mutableListOf<RepairWorked>()

    private fun card(tap: RepairTap) = compose.setContent { OttoTheme { RepairCard(tap, onAnswer = { answers += it }) } }

    @Test
    fun theCardNamesTheRepairAndItsCodes() {
        card(RepairTap(fixedCase(RepairKind.SparkPlugs, "P0302", "P0301"), RepairKind.SparkPlugs))
        compose.onNodeWithText("Did the spark plugs fix it?").assertExists()
        compose.onNodeWithText("P0301, P0302").assertExists()
    }

    @Test
    fun aProblemWithNoCodeShowsItsSymptom() {
        card(RepairTap(fixedCase(RepairKind.OilPanGasket, symptom = Symptom.Leak), RepairKind.OilPanGasket))
        compose.onNodeWithText("Did the oil pan gasket fix it?").assertExists()
        compose.onNodeWithText("A leak").assertExists()
    }

    @Test
    fun everyRepairKindReadsAsAQuestionThatFitsTheWork() {
        var kind by mutableStateOf(RepairKind.IgnitionCoil)
        compose.setContent { OttoTheme { RepairCard(RepairTap(fixedCase(kind, "P0301"), kind), onAnswer = {}) } }
        RepairKind.entries.forEach {
            kind = it
            val question = when (it.work) {
                RepairWork.NewPart -> "Did the ${it.said} fix it?"
                RepairWork.FaultFixed -> "Did fixing the ${it.said} take care of it?"
                RepairWork.Unnamed -> "Did the repair fix it?"
            }
            compose.onNodeWithText(question).assertExists()
        }
    }

    @Test
    fun eachKeyGivesItsAnswer() {
        card(RepairTap(fixedCase(RepairKind.IgnitionCoil, "P0301"), RepairKind.IgnitionCoil))
        listOf("Yes", "No", "Not sure yet").forEach { compose.onNodeWithText(it).performClick() }
        assertEquals(listOf(RepairWorked.Yes, RepairWorked.No, RepairWorked.NotSure), answers)
    }
}
