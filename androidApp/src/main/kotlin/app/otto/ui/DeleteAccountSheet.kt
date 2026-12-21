package app.otto.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.theme.OttoTheme

@Composable
fun DeleteAccountSheet(state: DeleteAccount, actions: DeleteDataActions) {
    when (state) {
        DeleteAccount.Closed -> Unit
        DeleteAccount.Deleted -> Sheet(
            title = stringResource(R.string.account_deleted),
            onDismiss = actions.onClose,
            buttons = { MainButton(stringResource(R.string.done), actions.onClose, Modifier.weight(1f)) },
        )
        is DeleteAccount.Asking -> AskSheet(failed = state.failed, deleting = false, actions)
        DeleteAccount.Deleting -> AskSheet(failed = false, deleting = true, actions)
    }
}

@Composable
private fun AskSheet(failed: Boolean, deleting: Boolean, actions: DeleteDataActions) {
    val delete = when {
        deleting -> R.string.account_deleting
        failed -> R.string.try_again
        else -> R.string.delete
    }
    Sheet(
        title = stringResource(R.string.delete_account_title),
        onDismiss = { if (!deleting) actions.onClose() },
        buttons = {
            SecondButton(stringResource(R.string.cancel), actions.onClose, Modifier.weight(1f), enabled = !deleting)
            MainButton(stringResource(delete), actions.onDelete, Modifier.weight(1f), enabled = !deleting)
        },
    ) {
        Text(stringResource(R.string.delete_account_body), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        if (failed) {
            Text(
                stringResource(R.string.account_not_deleted),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = OttoTheme.type.strong,
                color = OttoTheme.colors.ink,
            )
        }
    }
}
