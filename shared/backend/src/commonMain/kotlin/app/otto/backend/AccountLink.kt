package app.otto.backend

import app.otto.model.UserName
import app.otto.voice.NameBook
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AccountLink(
    private val server: AccountServer,
    private val identity: IdentityTokens,
    private val store: AccountStore,
    private val names: NameBook,
    private val token: InstallToken,
    private val log: VoiceLog,
) {
    private val working = Mutex()
    private val shown = MutableStateFlow(loaded())

    val state: StateFlow<AccountState> = shown.asStateFlow()

    suspend fun signIn(provider: SignInProvider): SignInEnd = working.withLock {
        try {
            signInNow(provider)
        } catch (e: CancellationException) {
            throw e
        } catch (refused: BackendRefused) {
            log.write("sign-in refused: ${refused.message}")
            SignInEnd.Failed
        } catch (unreached: TransportException) {
            SignInEnd.Unreachable
        } catch (failed: Exception) {
            log.write("sign-in failed: ${failed::class.simpleName}")
            SignInEnd.Failed
        }
    }

    suspend fun signOut(): Boolean = working.withLock { reached("sign-out") { server.signOut() }.also { if (it) forgetHere() } }

    suspend fun deleteAccount(): Boolean = working.withLock {
        reached("account deletion") { server.deleteAccount() }.also {
            if (it) {
                attempt("install token not cleared after account deletion") { token.forget() }
                forgetHere()
            }
        }
    }

    suspend fun refresh() {
        working.withLock { refreshed() }
    }

    suspend fun agreeOnName() = working.withLock {
        val account = refreshed() ?: return@withLock
        val onPhone = attempt("phone name not read") { names.name() } ?: return@withLock
        val next = agreed(account, onPhone)
        if (next != account) keep(next)
    }

    suspend fun forgetOnPhone() = working.withLock { forgetHere() }

    private suspend fun signInNow(provider: SignInProvider): SignInEnd {
        val nonce = when (val issued = server.nonce()) {
            is NonceAnswer.Issued -> issued.nonce
            NonceAnswer.TooManyTries -> return SignInEnd.TooManyTries
        }
        val token = when (val issued = identity.token(provider, nonce)) {
            is ProviderToken.Issued -> issued
            ProviderToken.Cancelled -> return SignInEnd.Cancelled
            ProviderToken.NotSetUp -> return SignInEnd.NotSetUp
            ProviderToken.Failed -> return SignInEnd.Failed
        }
        val answer = when (val signed = server.signIn(provider, token.idToken)) {
            is SignInAnswer.SignedIn -> signed
            SignInAnswer.Refused -> return SignInEnd.Failed
            SignInAnswer.NotSetUp -> return SignInEnd.NotSetUp
            SignInAnswer.ProviderDown -> return SignInEnd.Unreachable
            SignInAnswer.TooManyTries -> return SignInEnd.TooManyTries
        }
        keep(Account(provider, answer.name ?: firstName(token.givenName)))
        return SignInEnd.SignedIn
    }

    private suspend fun firstName(given: String?): String? {
        val name = given?.let(UserName::heard)?.text ?: return null
        val onPhone = attempt("phone name not read") { names.name() } ?: return null
        return name.takeIf { onPhone !is UserName.Known && sent(it) }
    }

    private suspend fun refreshed(): Account? {
        val held = (shown.value as? AccountState.SignedIn)?.account ?: return null
        return when (val answer = attempt("profile not read") { server.profile() }) {
            is ProfileAnswer.Kept -> held.copy(name = answer.name).also { if (it != held) keep(it) }
            ProfileAnswer.SignedOut -> null.also { forgetHere() }
            null -> null
        }
    }

    private suspend fun agreed(account: Account, onPhone: UserName): Account {
        val here = (onPhone as? UserName.Known)?.text
        val changedHere = account.agreed != null && here != account.agreed
        return when {
            onPhone == UserName.Declined || here == account.name -> account.copy(agreed = account.name)
            here != null && (changedHere || account.name == null) -> if (sent(here)) account.copy(name = here, agreed = here) else account
            account.name != null && keptOnPhone(account.name) -> account.copy(agreed = account.name)
            else -> account
        }
    }

    private suspend fun sent(name: String): Boolean = reached("account rename") { server.rename(name) }

    private suspend fun keptOnPhone(name: String): Boolean = attempt("account name not kept on the phone") { names.save(UserName.Known(name)) } != null

    private fun keep(account: Account) {
        shown.value = AccountState.SignedIn(account)
        attemptNow("account not saved on the phone") { store.write(account.saved()) }
    }

    private fun forgetHere() {
        shown.value = AccountState.SignedOut
        attemptNow("account not cleared from the phone") { store.clear() }
    }

    private fun loaded(): AccountState {
        val saved = attemptNow("account not read from the phone") { store.read() } ?: return AccountState.SignedOut
        return Account.parse(saved)?.let(AccountState::SignedIn) ?: AccountState.SignedOut.also { log.write("saved account was unreadable") }
    }

    private suspend fun reached(what: String, work: suspend () -> Unit): Boolean = attempt("$what not done") { work() } != null

    private suspend fun <T : Any> attempt(failure: String, work: suspend () -> T): T? = try {
        work()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("$failure: ${e::class.simpleName}")
        null
    }

    private fun <T> attemptNow(failure: String, work: () -> T): T? = try {
        work()
    } catch (e: Exception) {
        log.write("$failure: ${e::class.simpleName}")
        null
    }
}
