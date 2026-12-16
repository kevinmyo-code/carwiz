package app.otto.garage

import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import app.otto.obd.LogTopic
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull

class GattLink internal constructor(
    private val peer: GattPeer,
    private val writeEnd: GattCharacteristic,
    private val maxWrite: Int,
    private val log: DebugLog,
) : ByteLink {
    private val acknowledged = writeEnd.properties and GattProperty.WRITE != 0

    override val incoming: Flow<ByteArray> = peer.received

    override suspend fun write(bytes: ByteArray) {
        for (chunk in bytes.writeChunks(maxWrite)) {
            val sent = withTimeoutOrNull(WRITE_ACK) { peer.write(writeEnd, chunk, acknowledged) }
            if (sent != true) {
                log.write(LogTopic.Ble, if (sent == null) "write of ${chunk.size} bytes not done within $WRITE_ACK" else "write refused for ${chunk.size} bytes")
                throw LinkClosedException()
            }
            if (!acknowledged) delay(UNACKNOWLEDGED_PACE)
        }
    }

    companion object {
        val CONNECT = 12.seconds
        val DISCOVERY = 8.seconds
        val NOTIFY_SETUP = 3.seconds
        val WRITE_ACK = 5.seconds
        private val UNACKNOWLEDGED_PACE = 10.milliseconds

        suspend fun open(peer: GattPeer, log: DebugLog): Connection<GattLink> {
            if (withTimeoutOrNull(CONNECT) { peer.connect() } != true) return failed(ScanProblem.CouldNotConnect, "no connection within $CONNECT", log)
            val characteristics = withTimeoutOrNull(DISCOVERY) { peer.characteristics() }
                ?: return failed(ScanProblem.CouldNotConnect, "services not discovered within $DISCOVERY", log)
            characteristics.forEach { log.write(LogTopic.Ble, "gatt ${it.service} ${it.uuid} properties=${it.properties}") }
            val ends = serialEnds(characteristics) ?: return failed(ScanProblem.NotAnAdapter, "no serial pair", log)
            val maxWrite = maxWriteForLimit(peer.writeLimit())
            log.write(LogTopic.Ble, "serial notify=${ends.notify.uuid} write=${ends.write.uuid} maxWrite=$maxWrite")
            if (withTimeoutOrNull(NOTIFY_SETUP) { peer.listen(ends.notify) } != true) log.write(LogTopic.Ble, "notifications not acknowledged, opening anyway")
            return Connection.Open(GattLink(peer, ends.write, maxWrite, log))
        }

        private fun failed(problem: ScanProblem, why: String, log: DebugLog): Connection.Failed {
            log.write(LogTopic.Ble, "connect failed: $problem, $why")
            return Connection.Failed(problem)
        }
    }
}
