package app.otto

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.otto.voice.AudioMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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
        assertTrue(app.vendorWiring.demoVoice, "a unit test's app must never reach Gemini or the backend, even when the debug BuildConfig holds GEMINI_API_KEY")
    }

    private fun pickupOfANewCall(): String {
        app.graph.currentCall.start(AudioMode.ChatOnly)
        shadowOf(Looper.getMainLooper()).idle()
        val pickup = checkNotNull(app.graph.currentCall.call.value).transcript.value.first().text
        app.graph.currentCall.close()
        shadowOf(Looper.getMainLooper()).idle()
        return pickup
    }

    private companion object {
        const val CALLS = 12
    }
}
