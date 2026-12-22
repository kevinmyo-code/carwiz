package app.otto.ios

import app.otto.sync.SyncCipher

internal class NativeSyncCipher(private val phone: PhoneCipher) : SyncCipher {
    override fun seal(key: ByteArray, plain: ByteArray, context: ByteArray): ByteArray =
        phone.seal(key.toNsData(), plain.toNsData(), context.toNsData()).toByteArray()

    override fun open(key: ByteArray, sealed: ByteArray, context: ByteArray): ByteArray? =
        phone.open(key.toNsData(), sealed.toNsData(), context.toNsData())?.toByteArray()

    override fun mac(key: ByteArray, data: ByteArray): ByteArray = phone.mac(key.toNsData(), data.toNsData()).toByteArray()
}
