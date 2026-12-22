package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.garage.CarToTake
import app.otto.garage.Giving
import app.otto.garage.SendState
import app.otto.garage.TakeEnd
import app.otto.garage.Taking
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.time.Instant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class HandoverShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val at = Instant.parse("2026-12-28T18:00:00Z")
    private val mine = CarId("mine")
    private val sent = car("2018 Toyota Corolla", reads(stored = codes("P0420"))).copy(vin = corollaVin).drivenTo(84_210)

    private fun shot(name: String, dark: Boolean, screen: @Composable (Modifier) -> Unit) {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) { screen(Modifier.fillMaxSize().background(OttoTheme.colors.page)) }
            }
        }
        val palette = if (dark) OttoColors.Dark else OttoColors.Light
        compose.activity.screen("$name-${if (dark) "dark" else "light"}").apply {
            assertCorner(palette.page)
            assertShows(palette.card)
        }
    }

    private fun give(name: String, state: SendState, dark: Boolean = false) =
        shot(name, dark) { GiveCarScreen("Daily driver", Giving(CarId("car"), state, busy = false), synced = false, noGiving, onBack = {}, modifier = it) }

    private fun take(name: String, taking: Taking, dark: Boolean = false) =
        shot(name, dark) { TakeCarScreen(taking, Units.UsCustomary, nameOf = { "My Corolla" }, TakeActions({}, {}, {}), it) }

    @Test
    fun give() = give("give-car", SendState.NotSent)

    @Test
    fun giveInTheDark() = give("give-car", SendState.NotSent, dark = true)

    @Test
    fun giveWaiting() = give("give-car-waiting", SendState.Waiting("https://otto.test/car/code#key", at))

    @Test
    fun giveReceived() = give("give-car-received", SendState.Received)

    @Test
    fun take() = take("take-car", Taking.Offered(CarToTake(sent, at, sellerAppConfirmed = true, joins = null)))

    @Test
    fun takeInTheDark() = take("take-car", Taking.Offered(CarToTake(sent, at, sellerAppConfirmed = true, joins = null)), dark = true)

    @Test
    fun takeIntoACarTheyHave() = take("take-car-joins", Taking.Offered(CarToTake(sent, at, sellerAppConfirmed = false, joins = mine)))

    @Test
    fun takeEnded() = take("take-car-ended", Taking.Ended(TakeEnd.Taken))
}
