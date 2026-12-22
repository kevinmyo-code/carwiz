package app.otto.sync

interface SyncCipher {
    fun seal(key: ByteArray, plain: ByteArray, context: ByteArray): ByteArray

    fun open(key: ByteArray, sealed: ByteArray, context: ByteArray): ByteArray?

    fun mac(key: ByteArray, data: ByteArray): ByteArray
}
