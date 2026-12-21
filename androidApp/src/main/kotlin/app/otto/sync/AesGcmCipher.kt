package app.otto.sync

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class AesGcmCipher : SyncCipher {
    private val random = SecureRandom()

    override fun seal(key: ByteArray, plain: ByteArray, context: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
        return nonce + gcm(Cipher.ENCRYPT_MODE, key, nonce, context).doFinal(plain)
    }

    override fun open(key: ByteArray, sealed: ByteArray, context: ByteArray): ByteArray? {
        if (sealed.size < NONCE_BYTES + TAG_BYTES) return null
        return try {
            gcm(Cipher.DECRYPT_MODE, key, sealed.copyOf(NONCE_BYTES), context).doFinal(sealed, NONCE_BYTES, sealed.size - NONCE_BYTES)
        } catch (notSealedHere: GeneralSecurityException) {
            null
        }
    }

    override fun mac(key: ByteArray, data: ByteArray): ByteArray =
        Mac.getInstance(HMAC).apply { init(SecretKeySpec(key, HMAC)) }.doFinal(data)

    private fun gcm(mode: Int, key: ByteArray, nonce: ByteArray, context: ByteArray): Cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BYTES * Byte.SIZE_BITS, nonce))
        updateAAD(context)
    }

    private companion object {
        const val HMAC = "HmacSHA256"
        const val NONCE_BYTES = 12
        const val TAG_BYTES = 16
    }
}
