@file:OptIn(ExperimentalUuidApi::class)

package app.otto.ios

import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.GattLink
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioAnswer
import app.otto.garage.RadioPermission
import app.otto.garage.RadioReadiness
import app.otto.garage.RadioSignals
import app.otto.garage.ScanProblem
import app.otto.garage.problem
import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.CoreBluetooth.CBCentralManager
import platform.CoreBluetooth.CBCentralManagerOptionShowPowerAlertKey
import platform.CoreBluetooth.CBManager
import platform.CoreBluetooth.CBManagerAuthorizationAllowedAlways
import platform.CoreBluetooth.CBManagerAuthorizationNotDetermined
import platform.CoreBluetooth.CBPeripheral
import platform.Foundation.NSUUID

internal class CoreBluetoothRadio(private val log: DebugLog) : AdapterRadio {
    private val queue = BluetoothQueue()
    private val signals = RadioSignals(::permission)
    private val events = CentralEvents(signals, log)
    private var central: CBCentralManager? = null

    override fun readiness(): RadioReadiness = signals.readiness()

    fun permission(): RadioPermission = when (CBManager.authorization) {
        CBManagerAuthorizationAllowedAlways -> RadioPermission.Allowed
        CBManagerAuthorizationNotDetermined -> RadioPermission.NotAsked
        else -> RadioPermission.Refused
    }

    suspend fun ask(): RadioAnswer {
        central()
        return signals.answered(ANSWERS).also { if (it is RadioAnswer.Unanswered) log.write(LogTopic.Ble, "permission prompt unanswered after ${it.waited}") }
    }

    override fun sightings(): Flow<NearbyAdapter> = callbackFlow {
        val ready = if (permission() == RadioPermission.Allowed) {
            central()
            signals.settled(SETTLES)
        } else {
            readiness()
        }
        if (ready != RadioReadiness.Ready) {
            log.write(LogTopic.Ble, "scan not started: $ready")
            close()
            return@callbackFlow
        }
        val manager = central()
        queue.run {
            events.watch(channel)
            manager.scanForPeripheralsWithServices(null, null)
        }
        log.write(LogTopic.Ble, "scan start")
        awaitClose {
            log.write(LogTopic.Ble, "scan stop")
            queue.post { if (events.unwatch(channel)) manager.stopScan() }
        }
    }

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> {
        if (permission() != RadioPermission.Allowed) return Connection.Failed(ScanProblem.NotAllowed)
        val manager = central()
        signals.settled(SETTLES).problem()?.let { return Connection.Failed(it) }
        log.write(LogTopic.Ble, "connect ${adapter.address}")
        val peripheral = queue.run { events.known(adapter.address) ?: remembered(manager, adapter.address) }
            ?: return Connection.Failed(ScanProblem.CouldNotConnect).also { log.write(LogTopic.Ble, "connect failed: iOS does not know ${adapter.address}") }
        val peer = CoreBluetoothPeer(manager, peripheral, events, queue, log)
        try {
            return when (val opened = GattLink.open(peer, log)) {
                is Connection.Failed -> opened
                is Connection.Open -> Connection.Open(use(opened.value))
            }
        } finally {
            peer.close()
        }
    }

    private suspend fun central(): CBCentralManager = queue.run {
        central ?: CBCentralManager(events, queue.queue, mapOf(CBCentralManagerOptionShowPowerAlertKey to false)).also { central = it }
    }

    private fun remembered(manager: CBCentralManager, address: String): CBPeripheral? {
        if (Uuid.parseOrNull(address) == null) return null
        return manager.retrievePeripheralsWithIdentifiers(listOf(NSUUID(uUIDString = address))).firstOrNull() as? CBPeripheral
    }

    private companion object {
        val SETTLES = 5.seconds
        val ANSWERS = 60.seconds
    }
}
