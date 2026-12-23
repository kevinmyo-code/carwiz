package app.otto.setup

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.os.PowerManager
import app.otto.BuildConfig
import app.otto.ble.bluetoothPermissions
import app.otto.voice.BatteryLimit
import app.otto.voice.BluetoothPower
import app.otto.voice.PhoneAccess
import app.otto.voice.PhoneState
import app.otto.voice.UpdateWaiting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class AndroidPhoneSetupTest {
    private val app = RuntimeEnvironment.getApplication()
    private val setup = AndroidPhoneSetup(app) { UpdateWaiting.Ready }
    private val bluetooth = shadowOf(checkNotNull(app.getSystemService(BluetoothManager::class.java).adapter))
    private val power = shadowOf(app.getSystemService(PowerManager::class.java))

    private fun allow(vararg permissions: String) = shadowOf(app).grantPermissions(*permissions)

    @Test
    fun aPhoneWithEverythingAllowed() = runTest {
        allow(Manifest.permission.RECORD_AUDIO, *bluetoothPermissions().toTypedArray())
        bluetooth.setEnabled(true)
        power.setIgnoringBatteryOptimizations(app.packageName, true)
        assertEquals(
            PhoneState(
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE,
                android.os.Build.VERSION.RELEASE,
                UpdateWaiting.Ready,
                PhoneAccess.Allowed,
                BluetoothPower.On,
                notifications = PhoneAccess.Allowed,
                microphone = PhoneAccess.Allowed,
                BatteryLimit.Unrestricted,
            ),
            setup.read(),
        )
    }

    @Test
    fun aPhoneWithEverythingOff() = runTest {
        shadowOf(app).denyPermissions(Manifest.permission.RECORD_AUDIO, *bluetoothPermissions().toTypedArray())
        bluetooth.setEnabled(false)
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        shadowOf(app.getSystemService(ActivityManager::class.java)).setBackgroundRestricted(true)
        val read = setup.read()
        assertEquals(listOf(PhoneAccess.NotAllowed, PhoneAccess.NotAllowed, PhoneAccess.NotAllowed), listOf(read.bluetooth, read.notifications, read.microphone))
        assertEquals(BluetoothPower.Off, read.bluetoothPower)
        assertEquals(BatteryLimit.Restricted, read.battery)
    }

    @Test
    fun aPhoneThatOptimizesBatteryUseSaysSo() = runTest {
        assertEquals(BatteryLimit.Optimized, setup.read().battery)
    }

    @Test
    @Config(sdk = [30])
    fun anOldPhoneWithLocationOffCannotSeeBluetoothDevices() = runTest {
        bluetooth.setEnabled(true)
        shadowOf(app.getSystemService(android.location.LocationManager::class.java)).setLocationEnabled(false)
        assertEquals(BluetoothPower.OnWithLocationOff, setup.read().bluetoothPower)
    }
}
