package app.otto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import app.otto.model.CarId
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class KeepsPlaceTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val car = Route.Car(CarId("Daily driver"))
    private val codes = Route.Codes(car.id)
    private lateinit var go: (Route) -> Unit

    private fun show(start: Route) = restoration.setContent {
        var route by rememberSaveable(stateSaver = Route.Saver) { mutableStateOf(start) }
        go = { route = it }
        KeepsPlace(route) { shown, _ ->
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("top of ${Route.saved(shown)}", Modifier.height(3_000.dp))
                Text("foot of ${Route.saved(shown)}")
            }
        }
    }

    private fun goTo(route: Route) = compose.runOnIdle { go(route) }

    private fun scrollDown(route: Route) = compose.onNodeWithText("foot of ${Route.saved(route)}").performScrollTo()

    private fun assertScrolledDown(route: Route) = compose.onNodeWithText("foot of ${Route.saved(route)}").assertIsDisplayed()

    private fun assertAtTheTop(route: Route) = compose.onNodeWithText("foot of ${Route.saved(route)}").assertIsNotDisplayed()

    @Test
    fun goingBackReturnsToTheSameSpot() {
        show(car)
        scrollDown(car)
        goTo(codes)
        assertAtTheTop(codes)
        goTo(car)
        assertScrolledDown(car)
    }

    @Test
    fun aScreenThatWasLeftOpensAtTheTopAgain() {
        show(car)
        goTo(codes)
        scrollDown(codes)
        goTo(car)
        goTo(codes)
        assertAtTheTop(codes)
    }

    @Test
    fun theSpotOutlivesTheApp() {
        show(car)
        scrollDown(car)
        goTo(codes)
        restoration.emulateSavedInstanceStateRestore()
        goTo(car)
        assertScrolledDown(car)
        goTo(Route.Home)
        goTo(car)
        assertAtTheTop(car)
    }
}
