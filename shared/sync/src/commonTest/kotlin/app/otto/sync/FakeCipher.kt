package app.otto.sync

class FakeCipher : SyncCipher {
    private var sealed = 0

    override fun seal(key: ByteArray, plain: ByteArray, context: ByteArray): ByteArray {
        val nonce = mac(key, "${sealed++}".encodeToByteArray()).copyOf(NONCE_BYTES)
        return nonce + plain + tag(key, nonce, plain, context)
    }

    override fun open(key: ByteArray, sealed: ByteArray, context: ByteArray): ByteArray? {
        val nonce = sealed.copyOf(NONCE_BYTES)
        val plain = sealed.copyOfRange(NONCE_BYTES, sealed.size - TAG_BYTES)
        return plain.takeIf { tag(key, nonce, it, context).contentEquals(sealed.copyOfRange(sealed.size - TAG_BYTES, sealed.size)) }
    }

    override fun mac(key: ByteArray, data: ByteArray): ByteArray {
        val lanes = LongArray(LANES) { SEED + it }
        for (byte in key + data) for (lane in lanes.indices) lanes[lane] = (lanes[lane] xor byte.toLong()) * (PRIME + 2 * lane)
        return ByteArray(LANES * Long.SIZE_BYTES) { at -> (lanes[at / Long.SIZE_BYTES] ushr (Byte.SIZE_BITS * (at % Long.SIZE_BYTES))).toByte() }
    }

    private fun tag(key: ByteArray, nonce: ByteArray, plain: ByteArray, context: ByteArray) = mac(key, nonce + context + plain).copyOf(TAG_BYTES)

    private companion object {
        const val NONCE_BYTES = 12
        const val TAG_BYTES = 16
        const val LANES = 4
        const val SEED = -3750763034362895579L
        const val PRIME = 1099511628211L
    }
}
