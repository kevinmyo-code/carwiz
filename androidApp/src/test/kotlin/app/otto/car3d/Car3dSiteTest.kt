package app.otto.car3d

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import app.otto.OttoApplication
import app.otto.garage.model3d.CAR_BIN
import app.otto.garage.model3d.CAR_JSON
import app.otto.garage.model3d.Car3dModel
import app.otto.garage.model3d.CarSpot
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import okio.Path.Companion.toOkioPath
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Car3dSiteTest {
    private val folder = createTempDirectory("model").toFile()
    private val model = Car3dModel(
        File(folder, CAR_JSON).apply { writeText(carJson()) }.toOkioPath(),
        File(folder, CAR_BIN).apply { writeBytes(carBin()) }.toOkioPath(),
        setOf(CarSpot.Hood),
    )
    private val site = Car3dSite(ApplicationProvider.getApplicationContext<OttoApplication>().assets::open, model)

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    private fun answer(url: String) = site.answer(Uri.parse(url))

    private fun assertBlocked(url: String) {
        val answer = answer(url)
        assertEquals(404, answer.statusCode, url)
        assertEquals(0, answer.data.readBytes().size, url)
    }

    @Test
    fun thePageItsTwoScriptsAndTheModelAreServedWithTheirTypes() {
        val html = answer(Car3dSite.START)
        assertEquals("text/html", html.mimeType)
        assertTrue("stage.js" in html.data.reader().readText())
        for (script in listOf("stage.js", "car-view.js")) {
            val answer = answer("https://car3d.invalid/$script")
            assertEquals("text/javascript", answer.mimeType)
            assertTrue(answer.data.readBytes().isNotEmpty())
        }
        assertEquals(carJson(), answer("https://car3d.invalid/car.json").data.reader().readText())
        assertContentEquals(carBin(), answer("https://car3d.invalid/car.bin").data.readBytes())
    }

    @Test
    fun everyOtherAddressIsBlocked() {
        listOf(
            "https://example.com/index.html", "http://car3d.invalid/index.html", "https://car3d.invalid:8443/index.html", "https://car3d.invalid/",
            "https://car3d.invalid/favicon.ico", "https://car3d.invalid/../car.json", "https://car3d.invalid/%2e%2e/garage.json", "file:///index.html", "data:text/html,hi",
        ).forEach(::assertBlocked)
    }

    @Test
    fun aModelThatWasRemovedIsBlockedAndDoesNotThrow() {
        model.bin.toFile().delete()
        assertBlocked("https://car3d.invalid/car.bin")
    }
}
