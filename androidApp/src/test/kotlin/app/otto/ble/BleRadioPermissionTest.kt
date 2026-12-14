package app.otto.ble

import android.Manifest
import android.bluetooth.BluetoothManager
import app.otto.garage.Connection
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.garage.ScanProblem
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class BleRadioPermissionTest {
    private val app = RuntimeEnvironment.getApplication()
    private val bluetooth = checkNotNull(app.getSystemService(BluetoothManager::class.java).adapter)
    private val radio = BleRadio(app, DebugLog { _, _ -> })
    private val adapter = NearbyAdapter("00:11:22:33:44:55", "OBDII")

    private fun scansRunning() = shadowOf(bluetooth.bluetoothLeScanner).scanCallbacks.size

    @Test
    fun connectWithoutNearbyDevicesPermissionIsNotAllowed() = runTest {
        shadowOf(app).denyPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        var used = false
        assertEquals(Connection.Failed(ScanProblem.NotAllowed), radio.connect(adapter) { used = true })
        assertTrue(!used)
    }

    @Test
    fun aPermissionAllowedAfterARefusalIsSeenByTheNextSearch() {
        shadowOf(bluetooth).setEnabled(true)
        shadowOf(app).denyPermissions(*bluetoothPermissions().toTypedArray())
        assertEquals(RadioReadiness.NotAllowed, radio.readiness())
        shadowOf(app).grantPermissions(*bluetoothPermissions().toTypedArray())
        assertEquals(RadioReadiness.Ready, radio.readiness())
    }

    @Test
    fun sightingsWithoutScanPermissionEndWithoutScanning() = runTest {
        shadowOf(bluetooth).setEnabled(true)
        shadowOf(app).denyPermissions(Manifest.permission.BLUETOOTH_SCAN)
        assertEquals(emptyList(), withTimeout(1.seconds) { radio.sightings().toList() })
        assertEquals(0, scansRunning())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun sightingsWithScanPermissionScan() = runTest {
        shadowOf(bluetooth).setEnabled(true)
        shadowOf(app).grantPermissions(Manifest.permission.BLUETOOTH_SCAN)
        val collecting = launch { radio.sightings().collect {} }
        runCurrent()
        assertEquals(1, scansRunning())
        collecting.cancel()
    }
}
