package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.backend.AccountLink
import app.otto.backend.AccountState
import app.otto.backend.SignInEnd
import app.otto.backend.SignInProvider
import app.otto.sync.SyncState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AccountWork { None, SigningIn, SigningOut }

enum class AccountToast { SignedOut, SignOutFailed, SignInNotSetUp, SignInTooMany, SignInUnreachable, SignInFailed }

class AccountNotice(val toast: AccountToast)

sealed interface DeleteAccount {
    data object Closed : DeleteAccount

    data class Asking(val failed: Boolean = false) : DeleteAccount

    data object Deleting : DeleteAccount

    data object Deleted : DeleteAccount
}

data class AccountView(
    val state: AccountState,
    val work: AccountWork = AccountWork.None,
    val delete: DeleteAccount = DeleteAccount.Closed,
    val sync: SyncState = SyncState.Off,
    val canSignIn: Boolean = true,
) {
    val hidden: Boolean get() = !canSignIn && state == AccountState.SignedOut
}

class AccountViewModel(
    private val session: AccountLink,
    sync: StateFlow<SyncState>,
    private val signOutInStep: suspend () -> Boolean,
    private val addToAccount: suspend () -> Unit,
    private val deleteAccount: suspend () -> Boolean,
    private val canSignIn: Boolean = true,
) : ViewModel() {
    private val working = MutableStateFlow(AccountWork.None)
    private val deleting = MutableStateFlow<DeleteAccount>(DeleteAccount.Closed)
    private val shownNotice = MutableStateFlow<AccountNotice?>(null)

    val view: StateFlow<AccountView> = combine(session.state, working, deleting, sync) { state, work, delete, step -> AccountView(state, work, delete, step, canSignIn) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccountView(session.state.value, sync = sync.value, canSignIn = canSignIn))

    val notice: StateFlow<AccountNotice?> = shownNotice.asStateFlow()

    fun refresh() {
        viewModelScope.launch { session.refresh() }
    }

    fun signIn() = busyWith(AccountWork.SigningIn) { session.signIn(SignInProvider.Google).toast }

    fun signOut() = busyWith(AccountWork.SigningOut) { if (signOutInStep()) AccountToast.SignedOut else AccountToast.SignOutFailed }

    fun addToThisAccount() {
        viewModelScope.launch { addToAccount() }
    }

    fun noticeGone(notice: AccountNotice) {
        shownNotice.compareAndSet(notice, null)
    }

    fun askDelete() {
        if (deleting.value == DeleteAccount.Closed) deleting.value = DeleteAccount.Asking()
    }

    fun delete() {
        if (deleting.value !is DeleteAccount.Asking) return
        deleting.value = DeleteAccount.Deleting
        viewModelScope.launch {
            deleting.value = if (deleteAccount()) DeleteAccount.Deleted else DeleteAccount.Asking(failed = true)
        }
    }

    fun closeDelete() {
        if (deleting.value != DeleteAccount.Deleting) deleting.value = DeleteAccount.Closed
    }

    private fun busyWith(work: AccountWork, step: suspend () -> AccountToast?) {
        if (working.value != AccountWork.None) return
        working.value = work
        viewModelScope.launch {
            try {
                step()?.let { shownNotice.value = AccountNotice(it) }
            } finally {
                working.value = AccountWork.None
            }
        }
    }
}

private val SignInEnd.toast: AccountToast?
    get() = when (this) {
        SignInEnd.SignedIn, SignInEnd.Cancelled -> null
        SignInEnd.NotSetUp -> AccountToast.SignInNotSetUp
        SignInEnd.TooManyTries -> AccountToast.SignInTooMany
        SignInEnd.Unreachable -> AccountToast.SignInUnreachable
        SignInEnd.Failed -> AccountToast.SignInFailed
    }
