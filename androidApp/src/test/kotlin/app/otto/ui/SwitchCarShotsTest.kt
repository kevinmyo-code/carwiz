package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.AdapterLamp
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SwitchCarShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val moose = car("Moose", reads())
    private val truck = car("Truck", reads())

    private fun home(name: String, dark: Boolean) {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    HomeScreen(
                        cars = listOf(moose, truck),
                        car = HomeCar.Own(moose),
                        notMine = null,
                        units = Units.UsCustomary,
                        callLive = false,
                        adapter = AdapterLamp.Connected,
                        scan = ScanState.Idle,
                        checkActions = noCheckActions,
                        rateAsk = null,
                        onRate = { _, _ -> },
                        onBuildOfferClosed = {},
                        onCall = {},
                        onGo = {},
                        onShown = {},
                        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
                        otherCar = truck,
                        ownCar = ownCarShown,
                    )
                }
            }
        }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Adapter in Truck"))
        compose.onNodeWithText("Switch").assertIsDisplayed()
        compose.activity.screen(name)
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun homeOffersTheOtherCarInLight() = home("home-switch-car-light", dark = false)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun homeOffersTheOtherCarInDark() = home("home-switch-car-dark", dark = true)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun theSwitchFitsAtTheLargestTextOnASmallPhone() = home("home-switch-car-large-light", dark = false)
}
