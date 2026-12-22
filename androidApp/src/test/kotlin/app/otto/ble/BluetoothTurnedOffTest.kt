package app.otto.ble

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.os.Looper
import app.otto.garage.Connection
import app.otto.garage.NearbyAdapter
import app.otto.obd.DebugLog
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(shadows = [AckingGatt::class])
class BluetoothTurnedOffTest {
    private val app = RuntimeEnvironment.getApplication()
    private val dongle = NearbyAdapter("00:11:22:33:44:55", "OBDII")
    private val radio = BleRadio(app, DebugLog { _, _ -> })

    @BeforeTest
    fun dongleInRange() {
        shadowOf(app).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val bluetooth = app.getSystemService(BluetoothManager::class.java).adapter
        bluetooth.getRemoteDevice(dongle.address).offersSerialPort { it.notifyConnection(dongle.address) }
    }

    private fun CoroutineScope.listening() = async { radio.connect(dongle) { link -> link.incoming.toList() } }

    private fun bluetoothTurns(state: Int) {
        app.sendBroadcast(Intent(BluetoothAdapter.ACTION_STATE_CHANGED).putExtra(BluetoothAdapter.EXTRA_STATE, state))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun bluetoothWatchers() =
        shadowOf(app).registeredReceivers.count { it.intentFilter.hasAction(BluetoothAdapter.ACTION_STATE_CHANGED) }

    @Test
    fun anOpenLinkEndsWhenBluetoothIsTurnedOff() = runTest {
        for (goingOff in listOf(BluetoothAdapter.STATE_TURNING_OFF, BluetoothAdapter.STATE_OFF)) {
            val link = listening()
            runCurrent()
            bluetoothTurns(goingOff)
            assertEquals(Connection.Open(emptyList()), withTimeout(1.seconds) { link.await() })
        }
    }

    @Test
    fun anOpenLinkStaysWhenBluetoothIsTurnedOn() = runTest {
        val link = listening()
        runCurrent()
        bluetoothTurns(BluetoothAdapter.STATE_ON)
        runCurrent()
        assertTrue(link.isActive)
        link.cancel()
    }

    @Test
    fun aLinkThatEndedNoLongerWatchesBluetooth() = runTest {
        val whileOpen = radio.connect(dongle) { bluetoothWatchers() }
        assertEquals(Connection.Open(1), whileOpen)
        assertEquals(0, bluetoothWatchers())
    }
}
