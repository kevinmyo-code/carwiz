package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.car3d.Car3dSite
import app.otto.car3d.carBuilds
import app.otto.car3d.importZip
import app.otto.garage.CodesStep
import app.otto.garage.model3d.Car3dShelf
import app.otto.storage.car3dFolder
import app.otto.storage.carBuildFolder
import app.otto.storage.carWalkFolder
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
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
    private val folder by lazy { car3dFolder(files.root, Dispatchers.Unconfined) }

    private fun show(step: CodesStep) {
        val models = Car3dShelf(folder, carBuilds(carBuildFolder(files.root, carWalkFolder(files.root), folder)), CoroutineScope(Dispatchers.Main.immediate))
        compose.setContent {
            OttoTheme {
                CodesScreen(gti, picked = true, step, CodesActions({}, {}, {}, {}), onOpenCode = {}, onShare = {}, onBack = {}, scanning = { CarScan(gti.id, models) })
            }
        }
        compose.waitForIdle()
    }

    private fun keepModel() = runBlocking { folder.importZip(gti.id) }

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
