package app.otto.backend

import android.app.Activity
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.play.core.integrity.IntegrityDialogRequest
import com.google.android.play.core.integrity.IntegrityManager
import com.google.android.play.core.integrity.IntegrityServiceException
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.IntegrityTokenResponse
import com.google.android.play.core.integrity.model.IntegrityErrorCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayIntegrityProverTest {
    private val requests = mutableListOf<IntegrityTokenRequest>()

    private fun proverAnswering(answer: Task<IntegrityTokenResponse>) = PlayIntegrityProver {
        object : IntegrityManager {
            override fun requestIntegrityToken(request: IntegrityTokenRequest): Task<IntegrityTokenResponse> {
                requests += request
                return answer
            }

            override fun showDialog(request: IntegrityDialogRequest): Task<Int> = error("Otto shows no Google dialog")
        }
    }

    private fun refused(code: Int): IntegrityServiceException =
        IntegrityServiceException::class.java
            .getDeclaredConstructor(Int::class.java, Boolean::class.java, Throwable::class.java)
            .apply { isAccessible = true }
            .newInstance(code, false, null)

    @Test
    fun theNonceReachesGoogleUnchangedAndTheTokenComesBack() = runTest {
        val nonce = "q83vEjRWeJASNFZ4kBI0VniQEjRWeJASNFZ4kBI0Vng"

        val proof = proverAnswering(Tasks.forResult(Token("the-token"))).prove(nonce)

        assertEquals(AppProof.PlayIntegrity("the-token"), proof)
        assertEquals(nonce, requests.single().nonce())
        assertNull(requests.single().cloudProjectNumber())
    }

    @Test
    fun everyCodeGoogleListsHasItsWordAndOnlyPassingTroubleIsTriedAgain() = runTest {
        val listed = mapOf(
            -1 to "api_not_available",
            -2 to "play_store_not_found",
            -3 to "network_error",
            -4 to "play_store_account_not_found",
            -5 to "app_not_installed",
            -6 to "play_services_not_found",
            -7 to "app_uid_mismatch",
            -8 to "too_many_requests",
            -9 to "cannot_bind_to_service",
            -10 to "nonce_too_short",
            -11 to "nonce_too_long",
            -12 to "google_server_unavailable",
            -13 to "nonce_is_not_base64",
            -14 to "play_store_version_outdated",
            -15 to "play_services_version_outdated",
            -16 to "cloud_project_number_is_invalid",
            -17 to "client_transient_error",
            -100 to "internal_error",
        )
        val triedAgain = setOf(-3, -8, -12, -17, -100)

        assertEquals(
            listed.map { (code, why) -> AppProof.Missing(why, code in triedAgain) },
            listed.keys.map { proverAnswering(Tasks.forException(refused(it))).prove("nonce") },
        )
        val inTheLibrary = IntegrityErrorCode::class.java.fields.map { it.getInt(null) }.toSet() - IntegrityErrorCode.NO_ERROR
        assertEquals(inTheLibrary, listed.keys)
    }

    @Test
    fun aCodeGoogleAddsLaterKeepsItsNumberAndIsNotTriedAgain() = runTest {
        assertEquals(AppProof.Missing("play_integrity_error_42", tryAgain = false), proverAnswering(Tasks.forException(refused(-42))).prove("nonce"))
    }

    @Test
    fun aLibraryThatCannotStartFailsTheProofAndNotTheApp() = runTest {
        assertFailsWith<IllegalStateException> { PlayIntegrityProver { error("no Play services here") }.prove("nonce") }
    }

    private class Token(private val value: String) : IntegrityTokenResponse() {
        override fun token(): String = value

        override fun showDialog(activity: Activity, dialog: Int): Task<Int> = error("Otto shows no Google dialog")
    }
}
