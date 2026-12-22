package app.otto.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.location.LocationManager
import android.os.Build
import androidx.core.location.LocationManagerCompat
import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.GattLink
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.garage.ScanProblem
import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class BleRadio(private val context: Context, private val log: DebugLog) : AdapterRadio {
    private val bluetooth = context.getSystemService(BluetoothManager::class.java)?.adapter

    override fun readiness(): RadioReadiness = when {
        !context.grants(bluetoothPermissions()) -> RadioReadiness.NotAllowed
        bluetooth?.isEnabled != true -> RadioReadiness.Off
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !locationOn() -> RadioReadiness.LocationOff
        else -> RadioReadiness.Ready
    }

    override fun sightings(): Flow<NearbyAdapter> = callbackFlow {
        val scanner = bluetooth?.bluetoothLeScanner
        if (scanner == null) {
            log.write(LogTopic.Ble, "no BLE scanner")
            close()
            return@callbackFlow
        }
        if (!context.grants(permissionsFor(BluetoothUse.Scan))) {
            log.write(LogTopic.Ble, "scan not allowed")
            close()
            return@callbackFlow
        }
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                trySend(NearbyAdapter(result.device.address, result.scanRecord?.deviceName))
            }

            override fun onScanFailed(errorCode: Int) {
                log.write(LogTopic.Ble, "scan failed error=$errorCode")
                close()
            }
        }
        log.write(LogTopic.Ble, "scan start")
        try {
            @SuppressLint("MissingPermission")
            scanner.startScan(null, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), callback)
        } catch (e: IllegalStateException) {
            log.write(LogTopic.Ble, "scan not started, Bluetooth went off: $e")
            close()
            return@callbackFlow
        }
        awaitClose {
            log.write(LogTopic.Ble, "scan stop")
            try {
                @SuppressLint("MissingPermission")
                scanner.stopScan(callback)
            } catch (e: IllegalStateException) {
                log.write(LogTopic.Ble, "scan already stopped, Bluetooth went off: $e")
            }
        }
    }

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> {
        val device = bluetooth?.getRemoteDevice(adapter.address) ?: return Connection.Failed(ScanProblem.BluetoothOff)
        if (!context.grants(permissionsFor(BluetoothUse.Connect))) return Connection.Failed(ScanProblem.NotAllowed)
        @SuppressLint("MissingPermission")
        val peer = BluetoothGattPeer.connectGatt(context, device, log) ?: return Connection.Failed(ScanProblem.CouldNotConnect)
        val bluetoothOff = BluetoothOffReceiver(peer::bluetoothWentOff)
        context.registerReceiver(bluetoothOff, BluetoothOffReceiver.changes)
        return try {
            when (val opened = GattLink.open(peer, log)) {
                is Connection.Failed -> opened
                is Connection.Open -> Connection.Open(use(opened.value))
            }
        } finally {
            context.unregisterReceiver(bluetoothOff)
            @SuppressLint("MissingPermission")
            peer.close()
        }
    }

    private fun locationOn(): Boolean =
        context.getSystemService(LocationManager::class.java)?.let(LocationManagerCompat::isLocationEnabled) == true
}
