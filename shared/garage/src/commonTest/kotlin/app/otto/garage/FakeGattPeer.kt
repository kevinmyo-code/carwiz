@file:OptIn(ExperimentalUuidApi::class, ExperimentalCoroutinesApi::class)

package app.otto.garage

import kotlin.time.Duration
import kotlin.uuid.ExperimentalUuidApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.takeWhile

val hm10Serial = GattCharacteristic(gattUuid("FFE0"), gattUuid("FFE1"), GattProperty.NOTIFY or GattProperty.WRITE_NO_RESPONSE)

class FakeGattPeer(
    var characteristics: List<GattCharacteristic>? = listOf(hm10Serial),
    var connects: Boolean = true,
    var connectTakes: Duration = Duration.ZERO,
    var discoveryTakes: Duration = Duration.ZERO,
    var listens: Boolean? = true,
    var limit: Int = 182,
    var writes: Boolean? = true,
    var dropsAfterChunks: Int? = null,
    notificationSize: Int = 3,
    private val elm: FakeElmLink = FakeElmLink(),
) : GattPeer {
    private var pending = ByteArray(0)
    private var dropped = false
    val chunks = mutableListOf<ByteArray>()
    val acknowledged = mutableListOf<Boolean>()
    val listenedTo = mutableListOf<GattCharacteristic>()

    override val received: Flow<ByteArray> = elm.incoming
        .flatMapConcat { reply -> reply.writeChunks(notificationSize).asFlow() }
        .takeWhile { !dropped }

    fun drop() {
        dropped = true
        elm.drop()
    }

    override suspend fun connect(): Boolean {
        delay(connectTakes)
        return connects
    }

    override suspend fun characteristics(): List<GattCharacteristic>? {
        delay(discoveryTakes)
        return characteristics
    }

    override suspend fun listen(to: GattCharacteristic): Boolean {
        listenedTo += to
        return listens ?: awaitCancellation()
    }

    override suspend fun writeLimit(): Int = limit

    override suspend fun write(to: GattCharacteristic, chunk: ByteArray, acknowledged: Boolean): Boolean {
        if (dropped) return false
        chunks += chunk
        this.acknowledged += acknowledged
        val answer = writes ?: awaitCancellation()
        if (!answer) return false
        if (chunks.size == dropsAfterChunks) drop()
        pending += chunk
        if (pending.last() == '\r'.code.toByte()) {
            elm.write(pending)
            pending = ByteArray(0)
        }
        return true
    }
}
