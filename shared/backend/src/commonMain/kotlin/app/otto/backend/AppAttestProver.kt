package app.otto.backend

import kotlin.io.encoding.Base64

class AppAttestProver(private val keys: AppAttestKeys) : AppProver {
    private var unattested: UnattestedKey? = null

    override suspend fun prove(nonce: String): AppProof {
        if (!keys.supported) return AppProof.Missing(UNSUPPORTED, tryAgain = false)
        return try {
            attested(nonce)
        } catch (failed: AppAttestFailed) {
            if (!failed.tryAgain) unattested = null
            AppProof.Missing(failed.why, failed.tryAgain)
        }
    }

    private suspend fun attested(nonce: String): AppProof {
        val clientDataHash = NONCE_ENCODING.decode(nonce)
        val key = unattested?.takeIf { it.nonce == nonce } ?: UnattestedKey(keys.generate(), nonce).also { unattested = it }
        val attestation = keys.attest(key.id, clientDataHash)
        unattested = null
        return AppProof.AppAttest(key.id, Base64.encode(attestation))
    }

    private class UnattestedKey(val id: String, val nonce: String)

    private companion object {
        const val UNSUPPORTED = "app_attest_unsupported"
        val NONCE_ENCODING = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
    }
}
