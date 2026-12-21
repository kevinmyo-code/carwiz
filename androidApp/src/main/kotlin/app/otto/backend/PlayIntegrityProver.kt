package app.otto.backend

import com.google.android.play.core.integrity.IntegrityManager
import com.google.android.play.core.integrity.IntegrityServiceException
import com.google.android.play.core.integrity.IntegrityTokenRequest
import kotlinx.coroutines.tasks.await

class PlayIntegrityProver(private val integrity: () -> IntegrityManager) : AppProver {
    override suspend fun prove(nonce: String): AppProof = try {
        val request = IntegrityTokenRequest.builder().setNonce(nonce).build()
        AppProof.PlayIntegrity(integrity().requestIntegrityToken(request).await().token())
    } catch (refused: IntegrityServiceException) {
        PlayIntegrityErrors.missing(refused.errorCode)
    }
}
