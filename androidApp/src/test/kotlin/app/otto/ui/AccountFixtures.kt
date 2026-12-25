package app.otto.ui

import app.otto.backend.AccountServer
import app.otto.backend.AccountLink
import app.otto.backend.AccountStore
import app.otto.backend.IdentityTokens
import app.otto.backend.InstallToken
import app.otto.backend.MemoryTokenStore
import app.otto.backend.NonceAnswer
import app.otto.backend.ProfileAnswer
import app.otto.backend.ProviderToken
import app.otto.backend.SignInAnswer
import app.otto.backend.SignInProvider
import app.otto.model.UserName
import app.otto.sync.SyncState
import app.otto.voice.NameBook
import app.otto.voice.VoiceLog
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

val noAccountActions = AccountActions(onSignIn = {}, onSignOut = {}, onAddToAccount = {}, delete = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}))

class FakeAccountServer : AccountServer {
    var nonceAnswer: NonceAnswer = NonceAnswer.Issued("nonce-1")
    var signInAnswer: SignInAnswer = SignInAnswer.SignedIn("Kevin", newUser = false)
    var reached = true
    var deleteHold: CompletableDeferred<Unit>? = null
    val signedInWith = mutableListOf<String>()

    override suspend fun nonce(): NonceAnswer = reach { nonceAnswer }

    override suspend fun signIn(provider: SignInProvider, token: ProviderToken.Issued): SignInAnswer = reach {
        signedInWith += token.idToken
        signInAnswer
    }

    override suspend fun signOut() = reach {}

    override suspend fun profile(): ProfileAnswer = reach { ProfileAnswer.Kept("Kevin") }

    override suspend fun rename(name: String) = reach {}

    override suspend fun deleteAccount() {
        deleteHold?.await()
        reach {}
    }

    private fun <T> reach(answer: () -> T): T = if (reached) answer() else throw IOException("offline")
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

class HeldIdentity : IdentityTokens {
    var answer: CompletableDeferred<ProviderToken> = CompletableDeferred(ProviderToken.Issued("google-id-token"))
    val nonces = mutableListOf<String>()

    override suspend fun token(provider: SignInProvider, nonce: String): ProviderToken {
        nonces += nonce
        return answer.await()
    }
}

fun accountViewModel(
    link: AccountLink,
    sync: StateFlow<SyncState> = MutableStateFlow(SyncState.Off),
    signOut: suspend () -> Boolean = link::signOut,
    addToAccount: suspend () -> Unit = {},
    canSignIn: Boolean = true,
) = AccountViewModel(link, sync, signOut, addToAccount, link::deleteAccount, canSignIn)

fun accountLink(server: AccountServer, identity: IdentityTokens, store: AccountStore = MemoryAccountStore()) = AccountLink(
    server,
    identity,
    store,
    object : NameBook {
        override suspend fun name(): UserName = UserName.NotAsked

        override suspend fun save(name: UserName) = Unit
    },
    InstallToken(MemoryTokenStore("install-token"), CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)) { "fresh-token" },
    VoiceLog {},
)
