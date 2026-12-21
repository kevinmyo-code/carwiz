package app.otto.backend

import android.content.Context
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.core.app.ApplicationProvider
import app.otto.voice.VoiceLog
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GoogleIdentityTokensTest {
    private val screen: Context = ApplicationProvider.getApplicationContext()
    private val asked = mutableListOf<GetCredentialRequest>()
    private val logged = mutableListOf<String>()
    private var answer: () -> GetCredentialResponse = {
        GetCredentialResponse(GoogleIdTokenCredential.Builder().setId("kevin@example.com").setIdToken(ID_TOKEN).setGivenName("Kevin").build())
    }

    private fun tokens(webClientId: String = WEB_CLIENT_ID, shown: Context? = screen) = GoogleIdentityTokens(webClientId, { shown }, VoiceLog(logged::add)) { _, request ->
        asked += request
        answer()
    }

    @Test
    fun googleIsAskedWithTheWebClientIdAndTheServersNonceAsGiven() = runTest {
        val token = tokens().token(SignInProvider.Google, "n0nce/+=")
        val issued = assertIs<ProviderToken.Issued>(token)
        assertEquals(ID_TOKEN to "Kevin", issued.idToken to issued.givenName)
        val option = assertIs<GetSignInWithGoogleOption>(asked.single().credentialOptions.single())
        assertEquals(WEB_CLIENT_ID to "n0nce/+=", option.serverClientId to option.nonce)
    }

    @Test
    fun aBuildWithNoClientIdIsNotSetUpAndNeverAsksGoogle() = runTest {
        assertEquals(ProviderToken.NotSetUp, tokens(webClientId = "").token(SignInProvider.Google, "nonce"))
        assertEquals(emptyList(), asked)
    }

    @Test
    fun appleIsNotSetUpOnAndroid() = runTest {
        assertEquals(ProviderToken.NotSetUp, tokens().token(SignInProvider.Apple, "nonce"))
        assertEquals(emptyList(), asked)
    }

    @Test
    fun aUserWhoClosesTheSheetCancelled() = runTest {
        answer = { throw GetCredentialCancellationException("closed") }
        assertEquals(ProviderToken.Cancelled, tokens().token(SignInProvider.Google, "nonce"))
    }

    @Test
    fun anyOtherRefusalFailsAndLogsOnlyItsKind() = runTest {
        answer = { throw NoCredentialException("no account for kevin@example.com") }
        assertEquals(ProviderToken.Failed, tokens().token(SignInProvider.Google, "nonce"))
        assertEquals(listOf("google sign-in failed: NoCredentialException"), logged)
    }

    @Test
    fun aCredentialThatIsNotAGoogleIdTokenFails() = runTest {
        answer = { GetCredentialResponse(PasswordCredential("kevin", "hunter2")) }
        assertEquals(ProviderToken.Failed, tokens().token(SignInProvider.Google, "nonce"))
    }

    @Test
    fun withNoScreenShownGoogleIsNeverAsked() = runTest {
        assertEquals(ProviderToken.Failed, tokens(shown = null).token(SignInProvider.Google, "nonce"))
        assertEquals(emptyList(), asked)
    }

    private companion object {
        const val WEB_CLIENT_ID = "123-abc.apps.googleusercontent.com"
        const val ID_TOKEN = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiIxMjMifQ.c2lnbmF0dXJl"
    }
}
