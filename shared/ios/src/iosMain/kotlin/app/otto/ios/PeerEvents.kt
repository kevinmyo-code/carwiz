package app.otto.ios

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import platform.CoreBluetooth.CBCharacteristic
import platform.CoreBluetooth.CBPeripheral
import platform.CoreBluetooth.CBPeripheralDelegateProtocol
import platform.CoreBluetooth.CBService
import platform.Foundation.NSError
import platform.darwin.NSObject

internal class PeerEvents(private val log: DebugLog) : NSObject(), CBPeripheralDelegateProtocol {
    private var gone = false
    private var connecting: CompletableDeferred<Boolean>? = null
    private var discovering: CompletableDeferred<List<CBCharacteristic>?>? = null
    private var servicesLeft = 0
    private var listening: CompletableDeferred<Boolean>? = null
    private var writing: CompletableDeferred<Boolean>? = null
    private var sendWhenReady: (() -> Unit)? = null

    val received = Channel<ByteArray>(Channel.UNLIMITED)

    suspend fun <T> ask(queue: BluetoothQueue, whenGone: T, start: (CompletableDeferred<T>) -> Unit): T {
        val answer = CompletableDeferred<T>()
        queue.post { if (gone) answer.complete(whenGone) else start(answer) }
        return answer.await()
    }

    fun expectConnect(answer: CompletableDeferred<Boolean>) {
        connecting = answer
    }

    fun expectDiscovery(answer: CompletableDeferred<List<CBCharacteristic>?>) {
        discovering = answer
    }

    fun expectListening(answer: CompletableDeferred<Boolean>) {
        listening = answer
    }

    fun expectWrite(answer: CompletableDeferred<Boolean>) {
        writing = answer
    }

    fun whenReadyToSend(readyNow: Boolean, answer: CompletableDeferred<Boolean>, send: () -> Unit) {
        val sendAndAnswer: () -> Unit = {
            send()
            answer.complete(true)
        }
        if (readyNow) sendAndAnswer() else {
            writing = answer
            sendWhenReady = sendAndAnswer
        }
    }

    fun connected(yes: Boolean) {
        connecting?.complete(yes)
        connecting = null
    }

    fun dropped() {
        gone = true
        received.close()
        connected(false)
        finishDiscovery(null)
        listening?.complete(false)
        writing?.complete(false)
        sendWhenReady = null
    }

    override fun peripheral(peripheral: CBPeripheral, didDiscoverServices: NSError?) {
        val services = peripheral.services?.filterIsInstance<CBService>()
        if (didDiscoverServices != null || services == null) {
            log.write(LogTopic.Ble, "service discovery failed: ${didDiscoverServices?.localizedDescription}")
            return finishDiscovery(null)
        }
        servicesLeft = services.size
        if (services.isEmpty()) return finishDiscovery(emptyList())
        services.forEach { peripheral.discoverCharacteristics(null, it) }
    }

    @ObjCSignatureOverride
    override fun peripheral(peripheral: CBPeripheral, didDiscoverCharacteristicsForService: CBService, error: NSError?) {
        if (error != null) log.write(LogTopic.Ble, "characteristics of ${didDiscoverCharacteristicsForService.UUID.UUIDString} not discovered: ${error.localizedDescription}")
        servicesLeft--
        if (servicesLeft > 0) return
        val services = peripheral.services.orEmpty().filterIsInstance<CBService>()
        finishDiscovery(services.flatMap { it.characteristics.orEmpty().filterIsInstance<CBCharacteristic>() })
    }

    @ObjCSignatureOverride
    override fun peripheral(peripheral: CBPeripheral, didUpdateValueForCharacteristic: CBCharacteristic, error: NSError?) {
        if (error != null) return log.write(LogTopic.Ble, "notification failed: ${error.localizedDescription}")
        didUpdateValueForCharacteristic.value?.toByteArray()?.let { received.trySend(it) }
    }

    @ObjCSignatureOverride
    override fun peripheral(peripheral: CBPeripheral, didWriteValueForCharacteristic: CBCharacteristic, error: NSError?) {
        if (error != null) log.write(LogTopic.Ble, "write failed: ${error.localizedDescription}")
        writing?.complete(error == null)
        writing = null
    }

    @ObjCSignatureOverride
    override fun peripheral(peripheral: CBPeripheral, didUpdateNotificationStateForCharacteristic: CBCharacteristic, error: NSError?) {
        if (error != null) log.write(LogTopic.Ble, "notifications refused: ${error.localizedDescription}")
        listening?.complete(error == null && didUpdateNotificationStateForCharacteristic.isNotifying)
        listening = null
    }

    override fun peripheralIsReadyToSendWriteWithoutResponse(peripheral: CBPeripheral) {
        val send = sendWhenReady ?: return
        sendWhenReady = null
        writing = null
        send()
    }

    private fun finishDiscovery(found: List<CBCharacteristic>?) {
        discovering?.complete(found)
        discovering = null
    }
}
