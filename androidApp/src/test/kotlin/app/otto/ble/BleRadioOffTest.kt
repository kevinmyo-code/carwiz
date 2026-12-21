package app.otto.ble

import android.Manifest
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanSettings
import app.otto.obd.DebugLog
import kotlin.test.BeforeTest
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
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowBluetoothLeScanner

private const val RADIO_OFF = "BT Adapter is not turned ON"

@Implements(BluetoothLeScanner::class)
class ScannerThatCannotStart {
    @Implementation
    fun startScan(filters: List<ScanFilter>?, settings: ScanSettings?, callback: ScanCallback?): Unit = throw IllegalStateException(RADIO_OFF)
}

@Implements(BluetoothLeScanner::class)
class ScannerThatCannotStop : ShadowBluetoothLeScanner() {
    @Implementation
    override fun stopScan(callback: ScanCallback?): Unit = throw IllegalStateException(RADIO_OFF)
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BleRadioOffTest {
    private val app = RuntimeEnvironment.getApplication()
    private val lines = mutableListOf<String>()
    private val radio = BleRadio(app, DebugLog { _, message -> lines += message })

    @BeforeTest
    fun allowScanning() {
        shadowOf(app.getSystemService(BluetoothManager::class.java).adapter).setEnabled(true)
        shadowOf(app).grantPermissions(Manifest.permission.BLUETOOTH_SCAN)
    }

    @Test
    @Config(shadows = [ScannerThatCannotStart::class])
    fun bluetoothTurnedOffJustBeforeTheScanEndsTheSightings() = runTest {
        assertEquals(emptyList(), withTimeout(1.seconds) { radio.sightings().toList() })
        assertTrue(lines.any { it.startsWith("scan not started, Bluetooth went off") }, lines.joinToString("\n"))
    }

    @Test
    @Config(shadows = [ScannerThatCannotStop::class])
    fun bluetoothTurnedOffDuringTheScanDoesNotThrowWhenTheSearchStops() = runTest {
        val collecting = launch { radio.sightings().collect {} }
        runCurrent()
        collecting.cancel()
        runCurrent()
        assertTrue(lines.any { it.startsWith("scan already stopped, Bluetooth went off") }, lines.joinToString("\n"))
    }
}
