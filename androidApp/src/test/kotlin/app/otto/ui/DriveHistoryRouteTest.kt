package app.otto.ui

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.DriveBook
import app.otto.garage.DriveHistoryPage
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.storage.DriveFolder
import app.otto.theme.OttoTheme
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DriveHistoryRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private val folder = createTempDirectory("drives").toFile()
    private val book = DriveBook(DriveFolder(folder))
    private val pages = CoroutineScope(Dispatchers.Unconfined)

    @AfterTest
    fun cleanUp() {
        pages.cancel()
        folder.deleteRecursively()
    }

    private fun shows(text: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun rotatingKeepsThePickedReading() {
        runBlocking { book.save(recordedDrive(startHour = 7, startMinute = 58, minutes = 23, trimFrom = 3.0)) }
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            OttoTheme {
                DriveHistoryRoute(CarId("daily"), open = { car, picked -> DriveHistoryPage(book, car, TimeZone::currentSystemDefault, pages, picked) }, Units.Metric, onBack = {})
            }
        }
        shows("Voltage")
        compose.onNodeWithText("Long trim, bank 1").assertIsSelected()
        compose.onNodeWithText("Voltage").performClick()
        compose.onNodeWithText("Voltage").assertIsSelected()
        restoration.emulateSavedInstanceStateRestore()
        shows("Voltage")
        compose.waitForIdle()
        compose.onNodeWithText("Voltage").assertIsSelected()
    }
}
