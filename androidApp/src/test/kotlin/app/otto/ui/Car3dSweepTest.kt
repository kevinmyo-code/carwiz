package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.car3d.Car3dSite
import app.otto.car3d.carBuilds
import app.otto.car3d.carZip
import app.otto.garage.CodesStep
import app.otto.storage.Car3dFolder
import app.otto.storage.CarBuildFolder
import app.otto.storage.CarWalkFolder
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class Car3dSweepTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val files = TemporaryFolder()

    private val gti = car("GTI")
    private val folder by lazy { Car3dFolder(files.root, Dispatchers.Unconfined) }

    private fun show(step: CodesStep) {
        val models = Car3dViewModel(folder, carBuilds(CarBuildFolder(files.root, files.root, CarWalkFolder(files.root), folder)))
        compose.setContent {
            OttoTheme {
                CodesScreen(gti, picked = true, step, CodesActions({}, {}, {}, {}), onOpenCode = {}, onShare = {}, onBack = {}, scanning = { CarScan(gti.id, models) })
            }
        }
        compose.waitForIdle()
    }

    private fun keepModel() = runBlocking { folder.import(gti.id) { carZip().inputStream() } }

    private fun pages() = compose.activity.webViews()

    @Test
    fun aScanSweepsOverTheCarsOwnModelOnceItIsReady() {
        keepModel()
        show(CodesStep.Scanning)
        assertEquals(Car3dSite.START, shadowOf(pages().single()).lastLoadedUrl)
        assertEquals(null, pages().single().lastScript())
        pages().single().says { ready() }
        compose.waitForIdle()
        assertEquals("window.sweep('#1d5fc4')", pages().single().lastScript())
    }

    @Test
    fun aViewerThatFailsLeavesTheDrawnCar() {
        keepModel()
        show(CodesStep.Scanning)
        pages().single().says { failed("no WebGL") }
        compose.waitForIdle()
        assertEquals(emptyList(), pages())
    }

    @Test
    fun aCarWithNoModelKeepsTheDrawnCar() {
        show(CodesStep.Scanning)
        assertEquals(emptyList(), pages())
    }

    @Test
    fun noScanOpensNoViewer() {
        keepModel()
        show(CodesStep.Idle)
        assertEquals(emptyList(), pages())
    }
}
