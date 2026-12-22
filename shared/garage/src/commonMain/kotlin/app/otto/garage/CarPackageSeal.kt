package app.otto.garage

import app.otto.sync.SyncCipher
import kotlin.io.encoding.Base64
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal class CarPackageSeal private constructor(private val cipher: SyncCipher, private val linkKey: ByteArray) {
    val key: String = BASE64.encode(linkKey)
    val claim: String = BASE64.encode(subkey("claim"))
    private val sealKey = subkey("seal")

    fun seal(plain: ByteArray): ByteArray = cipher.seal(sealKey, plain, CONTEXT)

    fun open(sealed: ByteArray): ByteArray? = if (sealed.size < OVERHEAD_BYTES) null else cipher.open(sealKey, sealed, CONTEXT)

    private fun subkey(use: String): ByteArray = cipher.mac(linkKey, "$FORMAT/$use".encodeToByteArray() + HKDF_FIRST_BLOCK)

    companion object {
        private const val FORMAT = "otto-car/1"
        private const val HKDF_FIRST_BLOCK: Byte = 1
        private const val OVERHEAD_BYTES = 28
        private val CONTEXT = FORMAT.encodeToByteArray()
        private val BASE64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

        @OptIn(ExperimentalUuidApi::class)
        fun new(cipher: SyncCipher) = CarPackageSeal(cipher, Uuid.random().toByteArray() + Uuid.random().toByteArray())

        fun of(link: TransferLink, cipher: SyncCipher): CarPackageSeal? = try {
            CarPackageSeal(cipher, BASE64.decode(link.key))
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
