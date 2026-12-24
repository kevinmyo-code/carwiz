package app.otto.voice

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.PowerManager
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.AudioDeviceInfoBuilder
import org.robolectric.shadows.ShadowPowerManager
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
class ScreenAtEarTest {
    private val app = RuntimeEnvironment.getApplication()
    private val audio = app.getSystemService(AudioManager::class.java)
    private val power = app.getSystemService(PowerManager::class.java)
    private val speaker = device(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
    private val earpiece = device(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE)
    private val carKit = device(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)
    private val headset = device(AudioDeviceInfo.TYPE_WIRED_HEADSET)

    private val goesDarkAtTheEar get() = ShadowPowerManager.getLatestWakeLock()?.isHeld == true

    private fun device(type: Int): AudioDeviceInfo = AudioDeviceInfoBuilder.newBuilder().setType(type).build()

    private fun routing(vararg devices: AudioDeviceInfo): AudioFocusRouting {
        shadowOf(audio).setAvailableCommunicationDevices(devices.toList())
        shadowOf(audio).setOutputDevices(devices.toList())
        return callAudioRouting(app, {}) { true }.routing
    }

    private fun focusChange(change: Int) {
        ReflectionHelpers.callInstanceMethod<AudioManager.OnAudioFocusChangeListener>(
            shadowOf(audio).lastAudioFocusRequest.audioFocusRequest,
            "getOnAudioFocusChangeListener",
        ).onAudioFocusChange(change)
    }

    @BeforeTest
    fun aPhoneWithAProximitySensor() = shadowOf(power).setIsWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, true)

    @AfterTest
    fun forgetTheLocks() = ShadowPowerManager.clearWakeLocks()

    @Test
    @Config(sdk = [30, 36])
    fun onlyTheEarpieceTurnsTheScreenOffAtTheEar() {
        val routing = routing(earpiece, speaker)
        routing.route(AudioMode.Speaker)
        assertFalse(goesDarkAtTheEar)
        routing.route(AudioMode.Handset)
        assertTrue(goesDarkAtTheEar)
        routing.route(AudioMode.Speaker)
        assertFalse(goesDarkAtTheEar)
        routing.route(AudioMode.Handset)
        routing.route(AudioMode.ChatOnly)
        assertFalse(goesDarkAtTheEar)
    }

    @Test
    @Config(sdk = [30, 36])
    fun theCallsEndLeavesTheScreenAlone() {
        val routing = routing(earpiece, speaker)
        routing.route(AudioMode.Handset)
        routing.release()
        assertFalse(goesDarkAtTheEar)
    }

    @Test
    @Config(sdk = [30, 36])
    fun aCallInTheCarKeepsTheScreenOn() {
        routing(earpiece, speaker, carKit).route(AudioMode.Handset)
        assertFalse(goesDarkAtTheEar)
    }

    @Test
    @Config(sdk = [30])
    fun aWiredHeadsetKeepsTheScreenOn() {
        routing(earpiece, speaker, headset).route(AudioMode.Handset)
        assertFalse(goesDarkAtTheEar)
    }

    @Test
    @Config(sdk = [30, 36])
    fun aHeldCallKeepsTheScreenOnUntilItComesBack() {
        routing(earpiece, speaker).route(AudioMode.Handset)
        focusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertFalse(goesDarkAtTheEar)
        focusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertTrue(goesDarkAtTheEar)
    }

    @Test
    fun aPhoneWithNoProximitySensorStillTakesTheCall() {
        shadowOf(power).setIsWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, false)
        assertTrue(routing(earpiece, speaker).route(AudioMode.Handset))
        assertFalse(goesDarkAtTheEar)
    }
}
