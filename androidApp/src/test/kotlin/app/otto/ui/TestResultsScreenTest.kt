package app.otto.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.cartools.TestResultsShown
import app.otto.theme.OttoTheme
import app.otto.voice.TestResults
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TestResultsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var readAgain = 0
    private var adapterOpened = 0

    private fun show(shown: TestResultsShown) = compose.setContent { OttoTheme { TestResultsScreen(shown, onReadAgain = { readAgain++ }, onAdapter = { adapterOpened++ }, onBack = {}) } }

    private fun show(results: TestResults) = show(TestResultsShown.Shown(results, canReadAgain = true))

    private fun assertRow(vararg texts: String) {
        val row = texts.map { hasText(it, substring = true) }.reduce { all, next -> all and next }
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(texts.first()))
        compose.onNode(row).assertExists()
    }

    private fun assertLine(text: String) {
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).assertExists()
    }

    @Test
    fun withoutAnAdapterThePageOpensTheAdapterPage() {
        show(TestResultsShown.Shown(TestResults.Unavailable("the adapter is not connected"), canReadAgain = false))
        compose.onNodeWithText("OBD adapter").performClick()
        assertEquals(1, adapterOpened)
    }

    @Test
    fun misfiresAreCountedForEachCylinderAndForAllOfThem() {
        show(truckTests)
        assertLine("Cylinder 1")
        assertLine("12 this drive · 3 average over the last ten")
        assertLine("0 this drive · 0 average over the last ten")
        assertLine("Not counted")
        assertLine("All cylinders")
        assertLine("1,012 this drive · 3 average over the last ten")
    }

    @Test
    fun aTestShowsItsMonitorValueLimitsAndOutcome() {
        show(truckTests)
        assertRow("Conversion efficiency", "Catalyst bank 1", "0.92", "Limit 0.1 to 0.8", "Failed")
        assertRow("Small leak", "0.31 kPa", "Limit 0.35 or less", "Close to the limit")
        assertRow("Switch time", "0.05 s", "Limit 0.01 or more", "Passed")
    }

    @Test
    fun aTestThatHasNotRunShowsNoValue() {
        show(truckTests)
        assertRow("Air flow", "Not run yet")
        compose.onNodeWithText("0 g/s", substring = true).assertDoesNotExist()
    }

    @Test
    fun whatCouldNotBeReadIsNamed() {
        show(truckTests)
        assertLine("Couldn't read: the heated catalyst")
    }

    @Test
    fun whileReadingItSaysSoAndCannotReadAgain() {
        show(TestResultsShown.Reading)
        compose.onNodeWithText("Reading the tests.").assertExists()
        compose.onNodeWithText("Read again").assertIsNotEnabled()
    }

    @Test
    fun readAgainAsksTheCarOnceMore() {
        show(TestResults.NoneReported)
        compose.onNodeWithText("This car doesn't share test results.").assertExists()
        compose.onNodeWithText("Read again").assertIsEnabled().performClick()
        assertEquals(1, readAgain)
    }

    @Test
    fun anOlderCarSaysItIsTooOld() {
        show(TestResults.OlderProtocol)
        compose.onNodeWithText("This car is too old to share test results.").assertExists()
    }

    @Test
    fun aReasonForNoResultsIsASentence() {
        show(TestResults.Unavailable("the adapter is not connected"))
        compose.onNodeWithText("The adapter is not connected.").assertExists()
    }
}
