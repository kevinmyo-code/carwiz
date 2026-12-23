package app.otto.car3d

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import app.otto.OttoApplication
import app.otto.garage.model3d.readyCars
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Car3dSiteTest {
    private val assets = ApplicationProvider.getApplicationContext<OttoApplication>().assets
    private val site = Car3dSite(assets::open, readyCars.first())

    private fun answer(url: String) = site.answer(Uri.parse(url))

    @Test
    fun thePageItsScriptsAndTheCarAreServedWithTheirTypes() {
        val html = answer(Car3dSite.START)
        assertEquals("text/html", html.mimeType)
        assertTrue("stage.js" in html.data.reader().readText())
        for (script in listOf("stage.js", "car-view.js", "three.js")) {
            val answer = answer("https://car3d.invalid/$script")
            assertEquals("text/javascript", answer.mimeType)
            assertTrue(answer.data.readBytes().isNotEmpty())
        }
        val car = answer("https://car3d.invalid/car.glb")
        assertEquals("model/gltf-binary", car.mimeType)
        assertContentEquals(assets.open("car3d/cars/${readyCars.first().file}").readBytes(), car.data.readBytes())
    }

    @Test
    fun everyOtherAddressIsBlocked() {
        listOf(
            "https://example.com/index.html", "http://car3d.invalid/index.html", "https://car3d.invalid:8443/index.html", "https://car3d.invalid/",
            "https://car3d.invalid/favicon.ico", "https://car3d.invalid/../car.glb", "https://car3d.invalid/%2e%2e/garage.json", "file:///index.html", "data:text/html,hi",
        ).forEach { url ->
            val answer = answer(url)
            assertEquals(404, answer.statusCode, url)
            assertEquals(0, answer.data.readBytes().size, url)
        }
    }
}
