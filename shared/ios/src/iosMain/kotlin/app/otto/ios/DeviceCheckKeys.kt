package app.otto.ios

import app.otto.backend.AppAttestFailed
import app.otto.backend.AppAttestKeys
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.DeviceCheck.DCAppAttestService
import platform.DeviceCheck.DCError
import platform.DeviceCheck.DCErrorDomain
import platform.Foundation.NSError

@OptIn(ExperimentalForeignApi::class)
internal class DeviceCheckKeys : AppAttestKeys {
    private val service get() = DCAppAttestService.sharedService

    override val supported: Boolean get() = service.supported

    override suspend fun generate(): String = answered { service.generateKeyWithCompletionHandler(it) }

    override suspend fun attest(keyId: String, clientDataHash: ByteArray): ByteArray =
        answered { service.attestKey(keyId, clientDataHash.toNsData(), it) }.toByteArray()

    private suspend fun <T : Any> answered(ask: ((T?, NSError?) -> Unit) -> Unit): T = suspendCancellableCoroutine { waiting ->
        ask { answer, error -> if (answer != null) waiting.resume(answer) else waiting.resumeWithException(failed(error)) }
    }

    private fun failed(error: NSError?): AppAttestFailed {
        if (error == null) return AppAttestFailed("app_attest_no_answer", tryAgain = false)
        return when (DCError.entries.firstOrNull { error.domain == DCErrorDomain && it.value == error.code }) {
            DCError.DCErrorServerUnavailable -> AppAttestFailed("server_unavailable", tryAgain = true)
            DCError.DCErrorUnknownSystemFailure -> AppAttestFailed("unknown_system_failure", tryAgain = false)
            DCError.DCErrorFeatureUnsupported -> AppAttestFailed("feature_unsupported", tryAgain = false)
            DCError.DCErrorInvalidInput -> AppAttestFailed("invalid_input", tryAgain = false)
            DCError.DCErrorInvalidKey -> AppAttestFailed("invalid_key", tryAgain = false)
            null -> AppAttestFailed("app_attest_error_${error.code.toString().removePrefix("-")}", tryAgain = false)
        }
    }
}
