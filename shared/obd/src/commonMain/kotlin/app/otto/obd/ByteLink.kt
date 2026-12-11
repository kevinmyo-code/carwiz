package app.otto.obd

import kotlinx.coroutines.flow.Flow

interface ByteLink {
    val incoming: Flow<ByteArray>

    suspend fun write(bytes: ByteArray)
}

class LinkClosedException : Exception("The adapter link closed")
