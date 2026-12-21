package app.otto.backend

fun interface AppProver {
    suspend fun prove(nonce: String): AppProof
}
