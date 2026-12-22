package app.otto.backend

import com.google.android.play.core.integrity.model.IntegrityErrorCode

object PlayIntegrityErrors {
    private val KNOWN = mapOf(
        IntegrityErrorCode.API_NOT_AVAILABLE to final("api_not_available"),
        IntegrityErrorCode.PLAY_STORE_NOT_FOUND to final("play_store_not_found"),
        IntegrityErrorCode.NETWORK_ERROR to transient("network_error"),
        IntegrityErrorCode.PLAY_STORE_ACCOUNT_NOT_FOUND to final("play_store_account_not_found"),
        IntegrityErrorCode.APP_NOT_INSTALLED to final("app_not_installed"),
        IntegrityErrorCode.PLAY_SERVICES_NOT_FOUND to final("play_services_not_found"),
        IntegrityErrorCode.APP_UID_MISMATCH to final("app_uid_mismatch"),
        IntegrityErrorCode.TOO_MANY_REQUESTS to transient("too_many_requests"),
        IntegrityErrorCode.CANNOT_BIND_TO_SERVICE to final("cannot_bind_to_service"),
        IntegrityErrorCode.NONCE_TOO_SHORT to final("nonce_too_short"),
        IntegrityErrorCode.NONCE_TOO_LONG to final("nonce_too_long"),
        IntegrityErrorCode.GOOGLE_SERVER_UNAVAILABLE to transient("google_server_unavailable"),
        IntegrityErrorCode.NONCE_IS_NOT_BASE64 to final("nonce_is_not_base64"),
        IntegrityErrorCode.PLAY_STORE_VERSION_OUTDATED to final("play_store_version_outdated"),
        IntegrityErrorCode.PLAY_SERVICES_VERSION_OUTDATED to final("play_services_version_outdated"),
        IntegrityErrorCode.CLOUD_PROJECT_NUMBER_IS_INVALID to final("cloud_project_number_is_invalid"),
        IntegrityErrorCode.CLIENT_TRANSIENT_ERROR to transient("client_transient_error"),
        IntegrityErrorCode.INTERNAL_ERROR to transient("internal_error"),
    )

    fun missing(code: Int): AppProof.Missing = KNOWN[code] ?: final("play_integrity_error_${code.toString().removePrefix("-")}")

    private fun transient(why: String) = AppProof.Missing(why, tryAgain = true)

    private fun final(why: String) = AppProof.Missing(why, tryAgain = false)
}
