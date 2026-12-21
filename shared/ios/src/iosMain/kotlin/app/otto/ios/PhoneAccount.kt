package app.otto.ios

import app.otto.backend.AccountSession
import app.otto.backend.AccountState
import app.otto.backend.SignInEnd
import app.otto.backend.SignInProvider
import app.otto.voice.FAILURE_SHOWN_FOR
import app.otto.voice.TOAST_SHOWN_FOR
import kotlin.time.DurationUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class PhoneAccount internal constructor(private val session: AccountSession?, private val screen: CoroutineScope) {
    val toastShownForSeconds: Double = TOAST_SHOWN_FOR.toDouble(DurationUnit.SECONDS)

    val failureShownForSeconds: Double = FAILURE_SHOWN_FOR.toDouble(DurationUnit.SECONDS)

    fun watch(onChange: (AccountState) -> Unit): CallWatch = CallWatch(
        screen.launch {
            if (session == null) onChange(AccountState.SignedOut) else session.state.collect { onChange(it) }
        },
    )

    fun signIn(provider: SignInProvider, onEnd: (SignInEnd) -> Unit) {
        screen.launch { onEnd(session?.signIn(provider) ?: SignInEnd.NotSetUp) }
    }

    fun signOut(onEnd: (Boolean) -> Unit) {
        screen.launch { onEnd(session?.signOut() ?: false) }
    }

    fun deleteAccount(onEnd: (Boolean) -> Unit) {
        screen.launch { onEnd(session?.deleteAccount() ?: false) }
    }

    fun refresh() {
        screen.launch { session?.refresh() }
    }
}
