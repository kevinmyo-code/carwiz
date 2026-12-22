package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.AdapterLamp
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoTheme
import app.otto.voice.GuestVin
import app.otto.voice.VinLookup
import app.otto.voice.check.CarCheck
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class CarCheckShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val pluggedIn = checked(scan = clearedRecently)
    private val mismatch = checked(scan = clearedRecently.copy(vin = GuestVin.LookedUp(dashVin, VinLookup.Decoded(soldAccord))))

    private fun shot(name: String, check: CarCheck, dark: Boolean, upTo: String? = null) {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    HomeScreen(
                        cars = listOf(builtTruck()),
                        car = HomeCar.Another(check),
                        units = Units.UsCustomary,
                        callLive = false,
                        picks = CarPicks(onPick = {}, onAnotherCar = {}, onAddCar = {}),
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
                    )
                }
            }
        }
        upTo?.let { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        compose.activity.screen(name)
    }

    @Test
    fun startInLight() = shot("check-start-light", CarCheck.Asking(), dark = false)

    @Test
    fun startInDark() = shot("check-start-dark", CarCheck.Asking(), dark = true)

    @Test
    fun vinOnlyInLight() = shot("check-vin-only-light", checked(), dark = false)

    @Test
    fun vinOnlyInDark() = shot("check-vin-only-dark", checked(), dark = true)

    @Test
    fun theFootOfAVinOnlyCheckInLight() = shot("check-vin-only-foot-light", checked(), dark = false, upTo = "Not in your garage. Otto saves nothing about it.")

    @Test
    fun pluggedInInLight() = shot("check-plugged-in-light", pluggedIn, dark = false)

    @Test
    fun pluggedInInDark() = shot("check-plugged-in-dark", pluggedIn, dark = true)

    @Test
    @Config(qualifiers = "w360dp-h1900dp-xhdpi")
    fun aWholePluggedInCheckInLight() = shot("check-plugged-in-whole-light", pluggedIn, dark = false)

    @Test
    fun mismatchInLight() = shot("check-mismatch-light", mismatch, dark = false)

    @Test
    fun mismatchInDark() = shot("check-mismatch-dark", mismatch, dark = true)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun startAtTheLargestTextOnASmallPhone() = shot("check-start-large-light", CarCheck.Asking(), dark = false, upTo = "Look it up")

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun mismatchAtTheLargestTextOnASmallPhone() = shot("check-mismatch-large-light", mismatch, dark = false, upTo = adVin.value)
}
