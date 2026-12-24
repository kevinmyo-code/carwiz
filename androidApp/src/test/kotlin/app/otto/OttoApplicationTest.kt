package app.otto

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.otto.model.CarId
import app.otto.ui.pdfFile
import app.otto.voice.AudioMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class OttoApplicationTest {
    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    @Test
    fun theNextCallNeverOpensWithTheLastCallsPickup() {
        val pickups = List(CALLS) { pickupOfANewCall() }
        assertEquals(emptyList(), pickups.zipWithNext().filter { (last, next) -> last == next }, "pickups $pickups")
    }

    @Test
    fun unitTestsTalkToTheDemoVendorsWhateverKeyTheBuildHolds() {
        assertTrue(app.vendorWiring.demoVoice, "a unit test's app must never reach the backend, even when the BuildConfig holds OTTO_BACKEND_URL")
    }

    @Test
    fun aDeletedCarTakesTheReportsMadeToShareWithIt() {
        val gti = CarId("gti")
        val report = pdfFile(app, "GTI history.pdf").apply { parentFile?.mkdirs() }
        report.writeText("the VIN and the history")
        runBlocking {
            app.graph.garage.update { it.add(gti, "GTI") }
            assertEquals(emptySet(), app.graph.carDeletion.delete(gti))
        }
        assertFalse(report.exists())
    }

    private fun pickupOfANewCall(): String {
        app.graph.currentCall.start(AudioMode.ChatOnly)
        val transcript = checkNotNull(app.graph.currentCall.call.value).transcript
        runMainUntil("the pickup") { transcript.value.isNotEmpty() }
        val pickup = transcript.value.first().text
        app.graph.currentCall.close()
        shadowOf(Looper.getMainLooper()).idle()
        return pickup
    }

    private companion object {
        const val CALLS = 12
    }
}
