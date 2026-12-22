package app.otto.ios

import app.otto.backend.AccountLink
import app.otto.backend.AccountState
import app.otto.backend.SignInEnd
import app.otto.backend.SignInProvider
import app.otto.graph.PhoneSync
import app.otto.sync.SyncState
import app.otto.voice.FAILURE_SHOWN_FOR
import app.otto.voice.TOAST_SHOWN_FOR
import kotlin.time.DurationUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal class SyncedAccount(val link: AccountLink, val sync: PhoneSync)

class PhoneAccount internal constructor(private val session: SyncedAccount?, private val screen: CoroutineScope) {
    val toastShownForSeconds: Double = TOAST_SHOWN_FOR.toDouble(DurationUnit.SECONDS)

    val failureShownForSeconds: Double = FAILURE_SHOWN_FOR.toDouble(DurationUnit.SECONDS)

    fun watch(onChange: (AccountState, SyncState) -> Unit): CallWatch = CallWatch(
        screen.launch {
            if (session == null) {
                onChange(AccountState.SignedOut, SyncState.Off)
            } else {
                combine(session.link.state, session.sync.state, ::Pair).collect { (account, sync) -> onChange(account, sync) }
            }
        },
    )

    fun signIn(provider: SignInProvider, onEnd: (SignInEnd) -> Unit) {
        screen.launch { onEnd(session?.link?.signIn(provider) ?: SignInEnd.NotSetUp) }
    }

    fun signOut(onEnd: (Boolean) -> Unit) {
        screen.launch { onEnd(session?.sync?.signOut() ?: false) }
    }

    fun deleteAccount(onEnd: (Boolean) -> Unit) {
        screen.launch { onEnd(session?.link?.deleteAccount() ?: false) }
    }

    fun addToThisAccount() {
        screen.launch { session?.sync?.addToThisAccount() }
    }

    fun refresh() {
        screen.launch { session?.link?.refresh() }
    }
}
