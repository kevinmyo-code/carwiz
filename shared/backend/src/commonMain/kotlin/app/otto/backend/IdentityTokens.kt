package app.otto.backend

fun interface IdentityTokens {
    suspend fun token(provider: SignInProvider, nonce: String): ProviderToken
}

sealed interface ProviderToken {
    class Issued(val idToken: String, val givenName: String? = null, val authorizationCode: String? = null) : ProviderToken

    data object Cancelled : ProviderToken

    data object NotSetUp : ProviderToken

    data object Failed : ProviderToken
}
