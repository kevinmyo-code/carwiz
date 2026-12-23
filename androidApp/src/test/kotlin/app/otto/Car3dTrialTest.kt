package app.otto

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import app.otto.model.CarId
import app.otto.settings.TEST_CODE
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
class Car3dTrialTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val gti = CarId("gti")

    private fun openSettings() {
        runBlocking { app.graph.garage.update { it.add(gti, "GTI") } }
        Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.onNodeWithContentDescription("Settings").performClick()
    }

    private fun tapTheTitle(times: Int, apartMs: Long = 100) = repeat(times) {
        compose.onNodeWithText("Settings").performTouchInput {
            advanceEventTime(apartMs)
            down(center)
            advanceEventTime(20)
            up()
        }
    }

    private fun type(code: String) {
        compose.onNode(hasSetTextAction()).performTextReplacement(code)
        compose.onNodeWithText("Open").performClick()
    }

    private fun openTheCar() {
        compose.onNodeWithContentDescription("Back").performClick()
    }

    private fun scrollTo(text: String) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))

    private fun waitFor(assertion: () -> Unit) = compose.waitUntil(READ_WITHIN) { runCatching(assertion).isSuccess }

    private fun assertNoHintOnTheCar() {
        openTheCar()
        scrollTo("Repair guides")
        for (hint in listOf("Or make it a 3D car", "Private trial", "Photograph your car")) assertFailsWith<AssertionError> { scrollTo(hint) }
    }

    @Test
    fun aLockedPhoneShowsNoRowAndNoSheet() {
        openSettings()
        tapTheTitle(6)
        compose.onNodeWithText(SHEET).assertDoesNotExist()
        assertNoHintOnTheCar()
    }

    @Test
    fun sevenSlowTapsOpenNothing() {
        openSettings()
        tapTheTitle(7, apartMs = 1_000)
        compose.onNodeWithText(SHEET).assertDoesNotExist()
    }

    @Test
    fun aWrongCodeSaysSoAndKeepsTheLock() {
        openSettings()
        tapTheTitle(7)
        type("nope")
        compose.onNodeWithText("That code didn't work.").assertExists()
        assertFalse(app.savedTrialLock.open.value)
        compose.onNodeWithText("Cancel").performClick()
        assertNoHintOnTheCar()
    }

    @Test
    fun theRightCodeOpensTheCarsOwn3dPage() {
        openSettings()
        tapTheTitle(7)
        type(TEST_CODE.lowercase())
        compose.onNodeWithText(SHEET).assertDoesNotExist()
        assertTrue(app.savedTrialLock.open.value)
        openTheCar()
        waitFor { scrollTo("Or make it a 3D car") }
        compose.onNodeWithText("Or make it a 3D car").performClick()
        waitFor { compose.onNodeWithText("Choose a 3D car file").assertExists() }
        compose.onNodeWithText("Photograph your car").performClick()
        waitFor { compose.onNodeWithText("Start").assertExists() }
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Choose a 3D car file").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        scrollTo("Or make it a 3D car")
    }

    private companion object {
        const val SHEET = "Enter your code"
        const val READ_WITHIN = 10_000L
    }
}
