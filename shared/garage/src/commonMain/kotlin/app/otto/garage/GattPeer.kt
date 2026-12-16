package app.otto.garage

import kotlinx.coroutines.flow.Flow

interface GattPeer {
    val received: Flow<ByteArray>

    suspend fun connect(): Boolean

    suspend fun characteristics(): List<GattCharacteristic>?

    suspend fun listen(to: GattCharacteristic): Boolean

    suspend fun writeLimit(): Int

    suspend fun write(to: GattCharacteristic, chunk: ByteArray, acknowledged: Boolean): Boolean
}
