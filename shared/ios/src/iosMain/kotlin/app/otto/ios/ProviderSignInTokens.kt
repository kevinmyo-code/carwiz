package app.otto.ios

import app.otto.backend.IdentityTokens
import app.otto.backend.ProviderToken
import app.otto.backend.SignInProvider
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

internal class ProviderSignInTokens(private val signIn: ProviderSignIn) : IdentityTokens {
    override suspend fun token(provider: SignInProvider, nonce: String): ProviderToken = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { done -> signIn.signIn(provider, nonce) { token -> if (done.isActive) done.resume(token) } }
    }
}
