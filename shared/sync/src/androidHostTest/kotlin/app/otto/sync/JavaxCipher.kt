package app.otto.sync

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class JavaxCipher : SyncCipher {
    override fun seal(key: ByteArray, plain: ByteArray, context: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes)
        return nonce + gcm(Cipher.ENCRYPT_MODE, key, nonce, context).doFinal(plain)
    }

    override fun open(key: ByteArray, sealed: ByteArray, context: ByteArray): ByteArray? = try {
        gcm(Cipher.DECRYPT_MODE, key, sealed.copyOf(NONCE_BYTES), context).doFinal(sealed, NONCE_BYTES, sealed.size - NONCE_BYTES)
    } catch (notOurs: GeneralSecurityException) {
        null
    }

    override fun mac(key: ByteArray, data: ByteArray): ByteArray =
        Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }.doFinal(data)

    private fun gcm(mode: Int, key: ByteArray, nonce: ByteArray, context: ByteArray): Cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        updateAAD(context)
    }

    private companion object {
        const val NONCE_BYTES = 12
        const val TAG_BITS = 128
    }
}
