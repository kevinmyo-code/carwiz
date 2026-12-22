package app.otto.backend

interface AccountServer {
    suspend fun nonce(): NonceAnswer

    suspend fun signIn(provider: SignInProvider, token: ProviderToken.Issued): SignInAnswer

    suspend fun signOut()

    suspend fun profile(): ProfileAnswer

    suspend fun rename(name: String)

    suspend fun deleteAccount()
}

sealed interface NonceAnswer {
    class Issued(val nonce: String) : NonceAnswer

    data object TooManyTries : NonceAnswer
}

sealed interface SignInAnswer {
    class SignedIn(val name: String?, val newUser: Boolean) : SignInAnswer

    data object Refused : SignInAnswer

    data object NotSetUp : SignInAnswer

    data object ProviderDown : SignInAnswer

    data object TooManyTries : SignInAnswer
}

sealed interface ProfileAnswer {
    class Kept(val name: String?) : ProfileAnswer

    data object SignedOut : ProfileAnswer
}
