package app.otto.ios

import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioPower
import app.otto.garage.RadioSignals
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.channels.SendChannel
import platform.CoreBluetooth.CBAdvertisementDataLocalNameKey
import platform.CoreBluetooth.CBCentralManager
import platform.CoreBluetooth.CBCentralManagerDelegateProtocol
import platform.CoreBluetooth.CBManagerStatePoweredOff
import platform.CoreBluetooth.CBManagerStatePoweredOn
import platform.CoreBluetooth.CBManagerStateUnauthorized
import platform.CoreBluetooth.CBManagerStateUnsupported
import platform.CoreBluetooth.CBPeripheral
import platform.Foundation.NSError
import platform.Foundation.NSNumber
import platform.darwin.NSObject

internal class CentralEvents(private val signals: RadioSignals, private val log: DebugLog) : NSObject(), CBCentralManagerDelegateProtocol {
    private val seen = mutableMapOf<String, CBPeripheral>()
    private val peers = mutableMapOf<String, PeerEvents>()
    private var sightings: SendChannel<NearbyAdapter>? = null

    fun known(address: String): CBPeripheral? = seen[address]

    fun attach(address: String, peer: PeerEvents) {
        peers[address] = peer
    }

    fun detach(address: String, peer: PeerEvents) {
        if (peers[address] === peer) peers.remove(address)
    }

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
        if (power != RadioPower.On) peers.values.toList().forEach(PeerEvents::dropped)
    }

    override fun centralManager(central: CBCentralManager, didDiscoverPeripheral: CBPeripheral, advertisementData: Map<Any?, *>, RSSI: NSNumber) {
        val address = didDiscoverPeripheral.identifier.UUIDString
        seen[address] = didDiscoverPeripheral
        val name = advertisementData[CBAdvertisementDataLocalNameKey] as? String ?: didDiscoverPeripheral.name
        sightings?.trySend(NearbyAdapter(address, name))
    }

    override fun centralManager(central: CBCentralManager, didConnectPeripheral: CBPeripheral) {
        log.write(LogTopic.Ble, "connected ${didConnectPeripheral.identifier.UUIDString}")
        peers[didConnectPeripheral.identifier.UUIDString]?.connected(true)
    }

    @ObjCSignatureOverride
    override fun centralManager(central: CBCentralManager, didFailToConnectPeripheral: CBPeripheral, error: NSError?) {
        log.write(LogTopic.Ble, "connect refused ${didFailToConnectPeripheral.identifier.UUIDString}: ${error?.localizedDescription}")
        peers[didFailToConnectPeripheral.identifier.UUIDString]?.connected(false)
    }

    @ObjCSignatureOverride
    override fun centralManager(central: CBCentralManager, didDisconnectPeripheral: CBPeripheral, error: NSError?) {
        log.write(LogTopic.Ble, "disconnected ${didDisconnectPeripheral.identifier.UUIDString}: ${error?.localizedDescription}")
        peers[didDisconnectPeripheral.identifier.UUIDString]?.dropped()
    }
}
