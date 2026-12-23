package app.otto

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import app.otto.model.CarId
import kotlin.test.Test
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
class Car3dPagesTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    private fun scrollTo(text: String) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))

    private fun waitFor(assertion: () -> Unit) = compose.waitUntil(READ_WITHIN) { runCatching(assertion).isSuccess }

    @Test
    fun theButtonOnHomeOpensThe3dCarThenTheWalkAndBackReturns() {
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        Robolectric.buildActivity(MainActivity::class.java).setup()
        waitFor { scrollTo("Or make it a 3D car") }
        compose.onNodeWithText("Or make it a 3D car").performClick()
        waitFor { compose.onNodeWithText("This car has no 3D model yet.").assertExists() }
        compose.onNodeWithText("Photograph your car").performClick()
        waitFor { compose.onNodeWithText("Start").assertExists() }
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("This car has no 3D model yet.").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        waitFor { scrollTo("Or make it a 3D car") }
    }

    private companion object {
        const val READ_WITHIN = 10_000L
    }
}
