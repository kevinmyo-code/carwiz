package app.otto.ios

import app.otto.garage.NearbyAdapter
import app.otto.garage.PeerRoutes
import app.otto.garage.RadioPower
import app.otto.garage.RadioSignals
import app.otto.garage.StandingConnect
import app.otto.garage.StandingRadio
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import platform.CoreBluetooth.CBAdvertisementDataLocalNameKey
import platform.CoreBluetooth.CBCentralManager
import platform.CoreBluetooth.CBCentralManagerDelegateProtocol
import platform.CoreBluetooth.CBCentralManagerRestoredStatePeripheralsKey
import platform.CoreBluetooth.CBManagerStatePoweredOff
import platform.CoreBluetooth.CBManagerStatePoweredOn
import platform.CoreBluetooth.CBManagerStateUnauthorized
import platform.CoreBluetooth.CBManagerStateUnsupported
import platform.CoreBluetooth.CBPeripheral
import platform.Foundation.NSError
import platform.Foundation.NSNumber
import platform.darwin.NSObject

internal class CentralEvents(private val signals: RadioSignals, radio: StandingRadio, private val log: DebugLog) : NSObject(), CBCentralManagerDelegateProtocol {
    private val seen = mutableMapOf<String, CBPeripheral>()
    private val peers = PeerRoutes<PeerEvents>(PeerEvents::connected, PeerEvents::dropped)
    private var sightings: SendChannel<NearbyAdapter>? = null
    private val arrived = Channel<String>(Channel.UNLIMITED)
    private val linkChanged = Channel<Unit>(Channel.CONFLATED)

    val standing = StandingConnect(radio, peers::holds, arrived::trySend)

    val arrivals: Flow<String> = arrived.receiveAsFlow()

    val linkChanges: Flow<Unit> = linkChanged.receiveAsFlow()

    fun known(address: String): CBPeripheral? = seen[address]

    fun keep(peripheral: CBPeripheral) {
        seen[peripheral.identifier.UUIDString] = peripheral
    }

    fun attach(address: String, peer: PeerEvents) = peers.attach(address, peer)

    fun detach(address: String, peer: PeerEvents): Boolean = peers.detach(address, peer)

    fun watch(into: SendChannel<NearbyAdapter>) {
        sightings = into
    }

    fun unwatch(from: SendChannel<NearbyAdapter>): Boolean {
        if (sightings !== from) return false
        sightings = null
        return true
    }

    override fun centralManagerDidUpdateState(central: CBCentralManager) {
        val power = when (central.state) {
            CBManagerStatePoweredOn -> RadioPower.On
            CBManagerStatePoweredOff, CBManagerStateUnauthorized, CBManagerStateUnsupported -> RadioPower.Off
            else -> RadioPower.Settling
        }
        log.write(LogTopic.Ble, "radio state=${central.state} power=$power")
        signals.powered(power)
        if (power != RadioPower.On) peers.dropAll()
        standing.powered(power == RadioPower.On)
    }

    override fun centralManager(central: CBCentralManager, willRestoreState: Map<Any?, *>) {
        val restored = (willRestoreState[CBCentralManagerRestoredStatePeripheralsKey] as? List<*>).orEmpty().filterIsInstance<CBPeripheral>()
        log.write(LogTopic.Ble, "iOS restored ${restored.map { "${it.identifier.UUIDString} state=${it.state}" }}")
        restored.forEach {
            keep(it)
            standing.restored(it.identifier.UUIDString)
        }
        linkChanged.trySend(Unit)
    }

    override fun centralManager(central: CBCentralManager, didDiscoverPeripheral: CBPeripheral, advertisementData: Map<Any?, *>, RSSI: NSNumber) {
        keep(didDiscoverPeripheral)
        val name = advertisementData[CBAdvertisementDataLocalNameKey] as? String ?: didDiscoverPeripheral.name
        sightings?.trySend(NearbyAdapter(didDiscoverPeripheral.identifier.UUIDString, name))
    }

    override fun centralManager(central: CBCentralManager, didConnectPeripheral: CBPeripheral) {
        val address = didConnectPeripheral.identifier.UUIDString
        log.write(LogTopic.Ble, "connected $address")
        linkChanged.trySend(Unit)
        peers.connected(address)
        standing.connected(address)
    }

    @ObjCSignatureOverride
    override fun centralManager(central: CBCentralManager, didFailToConnectPeripheral: CBPeripheral, error: NSError?) {
        val address = didFailToConnectPeripheral.identifier.UUIDString
        log.write(LogTopic.Ble, "connect refused $address: ${error?.localizedDescription}")
        peers.refused(address)
        standing.refused(address)
    }

    @ObjCSignatureOverride
    override fun centralManager(central: CBCentralManager, didDisconnectPeripheral: CBPeripheral, error: NSError?) {
        val address = didDisconnectPeripheral.identifier.UUIDString
        log.write(LogTopic.Ble, "disconnected $address: ${error?.localizedDescription}")
        linkChanged.trySend(Unit)
        peers.disconnected(address)
        standing.disconnected(address)
    }
}
