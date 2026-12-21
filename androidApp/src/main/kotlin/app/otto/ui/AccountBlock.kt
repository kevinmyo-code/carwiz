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
import app.otto.R
import app.otto.backend.Account
import app.otto.backend.AccountState
import app.otto.backend.SignInProvider
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.FAILURE_SHOWN_FOR
import app.otto.voice.TOAST_SHOWN_FOR
import kotlin.time.Duration

data class AccountActions(val onSignIn: () -> Unit, val onSignOut: () -> Unit, val delete: DeleteDataActions)

@Composable
fun AccountBlock(view: AccountView, actions: AccountActions) {
    ListBlock(head = stringResource(R.string.account)) {
        Column(Modifier.padding(top = OttoSpace.tight, bottom = OttoSpace.gutter), verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter)) {
            when (val state = view.state) {
                AccountState.SignedOut -> SignedOut(signingIn = view.work == AccountWork.SigningIn, actions.onSignIn)
                is AccountState.SignedIn -> SignedIn(state.account, busy = view.work != AccountWork.None, actions)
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
private fun SignedIn(account: Account, busy: Boolean, actions: AccountActions) {
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        Text(account.name ?: stringResource(R.string.account_signed_in), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Muted(stringResource(account.provider.withText))
    }
    SecondButton(stringResource(R.string.sign_out), actions.onSignOut, enabled = !busy)
    DeleteChoice(stringResource(R.string.delete_account_about), stringResource(R.string.delete_account), actions.delete.onAsk, enabled = !busy)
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
