package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.car3d.Car3dSite
import app.otto.garage.CodesStep
import app.otto.garage.SavedCar
import app.otto.model.CarDetails
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class Car3dSweepTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val moose = car("Moose").copy(told = CarDetails("Jeep", "Cherokee", 1999, null, null))

    private fun show(step: CodesStep, car: SavedCar = moose) {
        compose.setContent {
            OttoTheme {
                CodesScreen(car, picked = true, step, CodesActions({}, {}, {}, {}), onOpenCode = {}, onShare = {}, onBack = {}, scanning = { CarScan(car) })
            }
        }
        compose.waitForIdle()
    }

    private fun pages() = compose.activity.webViews()

    @Test
    fun aScanSweepsOverTheCarsOwnModelOnceItIsReady() {
        show(CodesStep.Scanning)
        assertEquals(Car3dSite.START, shadowOf(pages().single()).lastLoadedUrl)
        assertEquals(null, pages().single().lastScript())
        pages().single().says { ready() }
        compose.waitForIdle()
        assertEquals("window.sweep('#1d5fc4')", pages().single().lastScript())
    }

    @Test
    fun aViewerThatFailsLeavesTheDrawnCar() {
        show(CodesStep.Scanning)
        pages().single().says { failed("no WebGL") }
        compose.waitForIdle()
        assertEquals(emptyList(), pages())
    }

    @Test
    fun aCarWithNoModelKeepsTheDrawnCar() {
        show(CodesStep.Scanning, car("GTI"))
        assertEquals(emptyList(), pages())
    }

    @Test
    fun noScanOpensNoViewer() {
        show(CodesStep.Idle)
        assertEquals(emptyList(), pages())
    }
}
