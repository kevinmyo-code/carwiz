package app.otto.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.location.LocationManagerCompat
import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.garage.ScanProblem
import app.otto.obd.ByteLink
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

@SuppressLint("MissingPermission")
class BleRadio(private val context: Context) : AdapterRadio {
    private val bluetooth = context.getSystemService(BluetoothManager::class.java)?.adapter

    override fun readiness(): RadioReadiness = when {
        bluetoothPermissions().any { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED } -> RadioReadiness.NotAllowed
        bluetooth?.isEnabled != true -> RadioReadiness.Off
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !locationOn() -> RadioReadiness.LocationOff
        else -> RadioReadiness.Ready
    }

    override fun sightings(): Flow<NearbyAdapter> = callbackFlow {
        val scanner = bluetooth?.bluetoothLeScanner
        if (scanner == null) {
            close()
            return@callbackFlow
        }
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                trySend(NearbyAdapter(result.device.address, result.scanRecord?.deviceName))
            }

            override fun onScanFailed(errorCode: Int) {
                close()
            }
        }
        scanner.startScan(null, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), callback)
        awaitClose { scanner.stopScan(callback) }
    }

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> {
        val device = bluetooth?.getRemoteDevice(adapter.address) ?: return Connection.Failed(ScanProblem.BluetoothOff)
        return when (val opened = BleLink.open(context, device)) {
            is Connection.Failed -> opened
            is Connection.Open -> try {
                Connection.Open(use(opened.value))
            } finally {
                opened.value.close()
            }
        }
    }

    private fun locationOn(): Boolean =
        context.getSystemService(LocationManager::class.java)?.let(LocationManagerCompat::isLocationEnabled) == true
}
