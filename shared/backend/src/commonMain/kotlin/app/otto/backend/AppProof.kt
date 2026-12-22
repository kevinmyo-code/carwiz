package app.otto.backend

sealed interface AppProof {
    data class PlayIntegrity(val token: String) : AppProof

    data class AppAttest(val keyId: String, val attestation: String) : AppProof

    data class Missing(val why: String, val tryAgain: Boolean) : AppProof {
        init {
            require(WORD.matches(why)) { "the backend takes only a short snake_case word" }
        }
    }

    private companion object {
        val WORD = Regex("[a-z0-9_]{1,40}")
    }
}
