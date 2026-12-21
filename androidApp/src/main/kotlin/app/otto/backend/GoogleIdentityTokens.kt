package app.otto.backend

import android.content.Context
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import app.otto.voice.VoiceLog
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

class GoogleIdentityTokens(
    private val webClientId: String,
    private val shown: () -> Context?,
    private val log: VoiceLog,
    private val ask: suspend (Context, GetCredentialRequest) -> GetCredentialResponse = { context, request -> CredentialManager.create(context).getCredential(context, request) },
) : IdentityTokens {
    override suspend fun token(provider: SignInProvider, nonce: String): ProviderToken = when (provider) {
        SignInProvider.Google -> googleToken(nonce)
        SignInProvider.Apple -> ProviderToken.NotSetUp
    }

    private suspend fun googleToken(nonce: String): ProviderToken {
        if (webClientId.isEmpty()) return ProviderToken.NotSetUp
        val screen = shown() ?: return failed("no screen is shown to ask on")
        val request = GetCredentialRequest(listOf(GetSignInWithGoogleOption.Builder(webClientId).setNonce(nonce).build()))
        return try {
            issued(ask(screen, request).credential)
        } catch (cancelled: GetCredentialCancellationException) {
            ProviderToken.Cancelled
        } catch (refused: GetCredentialException) {
            failed(refused::class.simpleName)
        } catch (unreadable: GoogleIdTokenParsingException) {
            failed(unreadable::class.simpleName)
        }
    }

    private fun issued(credential: Credential): ProviderToken {
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) return failed("answered with ${credential.type}")
        val google = GoogleIdTokenCredential.createFrom(credential.data)
        return ProviderToken.Issued(google.idToken, google.givenName)
    }

    private fun failed(why: String?): ProviderToken {
        log.write("google sign-in failed: $why")
        return ProviderToken.Failed
    }
}
