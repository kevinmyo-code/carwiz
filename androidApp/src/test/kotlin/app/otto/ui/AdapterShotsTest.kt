package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.garage.AdapterLamp
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.garage.heldAdapter
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class AdapterShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val obdLink = NearbyAdapter("00:11:22:33:44:55", "OBDLink CX")
    private val found = listOf(obdLink, NearbyAdapter("66:77:88:99:AA:BB", "VEEPEAK"), NearbyAdapter("CC:DD:EE:FF:00:11", null))
    private val daily = car("Daily driver", reads())

    private fun shot(name: String, dark: Boolean, screen: @Composable () -> Unit): Bitmap {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) { screen() }
            }
        }
        return compose.activity.screen(name)
    }

    @Composable
    private fun Adapter(link: LinkState, scan: ScanState = ScanState.Idle) = AdapterScreen(
        link = link,
        held = link.heldAdapter,
        scan = scan,
        actions = ScanActions({}, {}, {}, {}, {}),
        onForget = {},
        onShareLog = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Home(lamp: AdapterLamp, dark: Boolean) = HomeScreen(
        cars = listOf(daily),
        car = HomeCar.Own(daily),
        notMine = null,
        units = Units.UsCustomary,
        callLive = false,
        adapter = lamp,
        scan = ScanState.Idle,
        checkActions = noCheckActions,
        rateAsk = null,
        onRate = { _, _ -> },
        onBuildOfferClosed = {},
        onCall = {},
        onGo = {},
        onShown = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        ownCar = ownCarShown,
    )

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun searching(dark: Boolean) = shot("adapter-searching-${look(dark)}", dark) {
        Adapter(LinkState.Connected(obdLink), ScanState.Searching(found, target = null))
    }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).sunk)
        assertShowsNot(palette(dark).call)
    }

    private fun none(dark: Boolean) = shot("adapter-none-${look(dark)}", dark) { Adapter(LinkState.Idle) }.apply {
        assertShows(palette(dark).card)
    }

    private fun lost(dark: Boolean) = shot("adapter-lost-${look(dark)}", dark) {
        Adapter(LinkState.Lost(obdLink, ScanProblem.NotAllowed), ScanState.Failed(ScanProblem.BluetoothOff, target = null))
    }.apply {
        assertShows(palette(dark).card)
    }

    private fun home(lamp: AdapterLamp, dark: Boolean) = shot("home-adapter-${lamp.name.lowercase()}-${look(dark)}", dark) { Home(lamp, dark) }.apply {
        assertShows(palette(dark).call)
    }

    @Test fun searchingInLight() { searching(dark = false) }

    @Test fun searchingInDark() { searching(dark = true) }

    @Test fun noAdapterInLight() { none(dark = false) }

    @Test fun noAdapterInDark() { none(dark = true) }

    @Test fun lostInLight() { lost(dark = false) }

    @Test fun lostInDark() { lost(dark = true) }

    @Test fun homeConnectedInLight() { home(AdapterLamp.Connected, dark = false) }

    @Test fun homeConnectedInDark() { home(AdapterLamp.Connected, dark = true) }

    @Test fun homeWaitingInLight() { home(AdapterLamp.Waiting, dark = false) }

    @Test fun homeWaitingInDark() { home(AdapterLamp.Waiting, dark = true) }

    @Test fun homeNoAdapterInLight() { home(AdapterLamp.NoAdapter, dark = false) }

    @Test fun homeNoAdapterInDark() { home(AdapterLamp.NoAdapter, dark = true) }

    @Test fun homeStoppedInLight() { home(AdapterLamp.Stopped, dark = false) }

    @Test fun homeStoppedInDark() { home(AdapterLamp.Stopped, dark = true) }
}
