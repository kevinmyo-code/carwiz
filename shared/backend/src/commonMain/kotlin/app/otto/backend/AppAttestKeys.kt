package app.otto.backend

interface AppAttestKeys {
    val supported: Boolean

    suspend fun generate(): String

    suspend fun attest(keyId: String, clientDataHash: ByteArray): ByteArray
}

class AppAttestFailed(val why: String, val tryAgain: Boolean) : Exception(why)
