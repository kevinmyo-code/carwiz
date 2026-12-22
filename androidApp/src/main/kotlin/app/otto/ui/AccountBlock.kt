package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.backend.Account
import app.otto.backend.AccountState
import app.otto.backend.SignInProvider
import app.otto.sync.SyncState
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.FAILURE_SHOWN_FOR
import app.otto.voice.TOAST_SHOWN_FOR
import kotlin.time.Duration

data class AccountActions(val onSignIn: () -> Unit, val onSignOut: () -> Unit, val onAddToAccount: () -> Unit, val delete: DeleteDataActions)

@Composable
fun AccountBlock(view: AccountView, actions: AccountActions) {
    ListBlock(head = stringResource(R.string.account)) {
        Column(Modifier.padding(top = OttoSpace.tight, bottom = OttoSpace.gutter), verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter)) {
            when (val state = view.state) {
                AccountState.SignedOut -> SignedOut(signingIn = view.work == AccountWork.SigningIn, actions.onSignIn)
                is AccountState.SignedIn -> SignedIn(state.account, view.sync, busy = view.work != AccountWork.None, actions)
            }
        }
    }
}

@Composable
private fun SignedOut(signingIn: Boolean, onSignIn: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Muted(stringResource(R.string.account_about))
        SecondButton(
            stringResource(if (signingIn) R.string.account_signing_in else R.string.account_google),
            onSignIn,
            enabled = !signingIn,
            leading = { Image(painterResource(R.drawable.ic_google), contentDescription = null, Modifier.size(OttoSize.brandMark)) },
        )
    }
}

@Composable
private fun SignedIn(account: Account, sync: SyncState, busy: Boolean, actions: AccountActions) {
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        Text(account.name ?: stringResource(R.string.account_signed_in), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Muted(stringResource(account.provider.withText))
    }
    sync.line?.let { SyncLine(stringResource(it), addable = sync == SyncState.AnotherAccount, busy, actions.onAddToAccount) }
    SecondButton(stringResource(R.string.sign_out), actions.onSignOut, enabled = !busy)
    DeleteChoice(stringResource(R.string.delete_account_about), stringResource(R.string.delete_account), actions.delete.onAsk, enabled = !busy)
}

@Composable
private fun SyncLine(line: String, addable: Boolean, busy: Boolean, onAdd: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Muted(line, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (addable) SecondButton(stringResource(R.string.sync_add_to_account), onAdd, enabled = !busy)
    }
}

@get:StringRes
private val SyncState.line: Int?
    get() = when (this) {
        SyncState.Off -> null
        SyncState.Working -> R.string.sync_working
        SyncState.InStep -> R.string.sync_in_step
        SyncState.Waiting -> R.string.sync_waiting
        SyncState.AnotherAccount -> R.string.sync_another_account
        SyncState.Full -> R.string.sync_full
        SyncState.NotSetUp -> R.string.sync_not_set_up
    }

@get:StringRes
private val SignInProvider.withText: Int
    get() = when (this) {
        SignInProvider.Google -> R.string.account_with_google
        SignInProvider.Apple -> R.string.account_with_apple
    }

@get:StringRes
val AccountToast.text: Int
    get() = when (this) {
        AccountToast.SignedOut -> R.string.signed_out
        AccountToast.SignOutFailed -> R.string.sign_out_failed
        AccountToast.SignInNotSetUp -> R.string.sign_in_not_set_up
        AccountToast.SignInTooMany -> R.string.sign_in_too_many
        AccountToast.SignInUnreachable -> R.string.sign_in_unreachable
        AccountToast.SignInFailed -> R.string.sign_in_failed
    }

val AccountToast.shownFor: Duration
    get() = if (this == AccountToast.SignedOut) TOAST_SHOWN_FOR else FAILURE_SHOWN_FOR
