package app.otto.backend

class FakeAccountServer : AccountServer {
    var nonce: NonceAnswer = NonceAnswer.Issued("nonce-1")
    var signIn: SignInAnswer = SignInAnswer.SignedIn(name = null, newUser = true)
    var profile: ProfileAnswer = ProfileAnswer.Kept(null)
    var unreachable = false
    var refusesRenames = false
    var profileReads = 0
    val renamed = mutableListOf<String>()
    val signedInWith = mutableListOf<Pair<SignInProvider, ProviderToken.Issued>>()
    var signedOut = 0
    var deleted = 0

    override suspend fun nonce(): NonceAnswer = reached { nonce }

    override suspend fun signIn(provider: SignInProvider, token: ProviderToken.Issued): SignInAnswer = reached {
        signedInWith += provider to token
        signIn
    }

    override suspend fun signOut() = reached { signedOut++ }.let {}

    override suspend fun profile(): ProfileAnswer = reached { profile.also { profileReads++ } }

    override suspend fun rename(name: String) = reached {
        if (refusesRenames) throw BackendRefused("profile rename answered 503")
        renamed += name
        profile = ProfileAnswer.Kept(name)
    }

    override suspend fun deleteAccount() = reached { deleted++ }.let {}

    private fun <T> reached(answer: () -> T): T {
        if (unreachable) throw TransportException("the connection dropped", null)
        return answer()
    }
}

class MemoryAccountStore(var saved: String? = null) : AccountStore {
    override fun read(): String? = saved

    override fun write(account: String) {
        saved = account
    }

    override fun clear() {
        saved = null
    }
}
