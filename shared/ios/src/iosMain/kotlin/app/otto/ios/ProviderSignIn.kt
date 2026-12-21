package app.otto.ios

import app.otto.backend.ProviderToken
import app.otto.backend.SignInProvider

interface ProviderSignIn {
    fun signIn(provider: SignInProvider, nonce: String, onEnd: (ProviderToken) -> Unit)
}
