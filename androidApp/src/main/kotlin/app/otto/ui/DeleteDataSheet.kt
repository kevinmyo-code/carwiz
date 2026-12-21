package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.privacy.DeletionEnd
import app.otto.privacy.ServerPart
import app.otto.theme.OttoTheme

data class DeleteDataActions(val onAsk: () -> Unit, val onDelete: () -> Unit, val onClose: () -> Unit)

@Composable
fun DeleteDataSheet(state: DeleteData, actions: DeleteDataActions) {
    when (state) {
        DeleteData.Closed -> Unit
        is DeleteData.Deleted -> Sheet(
            title = stringResource(R.string.my_data_deleted_title),
            onDismiss = actions.onClose,
            buttons = { MainButton(stringResource(R.string.done), actions.onClose, Modifier.weight(1f)) },
        ) {
            Text(stringResource(state.end.deletedText), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
            if (state.end.oldTokenKept) Text(stringResource(R.string.my_data_old_token_kept), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
        }
        is DeleteData.Asking -> AskSheet(state.accountKeepsCopy, state.problem, deleting = false, actions)
        is DeleteData.Deleting -> AskSheet(state.accountKeepsCopy, problem = null, deleting = true, actions)
    }
}

@Composable
private fun AskSheet(accountKeepsCopy: Boolean, problem: DeletionEnd.NotDone?, deleting: Boolean, actions: DeleteDataActions) {
    val delete = when {
        deleting -> R.string.deleting_my_data
        problem != null -> R.string.try_again
        else -> R.string.delete
    }
    Sheet(
        title = stringResource(R.string.delete_my_data_title),
        onDismiss = { if (!deleting) actions.onClose() },
        buttons = {
            SecondButton(stringResource(R.string.cancel), actions.onClose, Modifier.weight(1f), enabled = !deleting)
            MainButton(stringResource(delete), actions.onDelete, Modifier.weight(1f), enabled = !deleting)
        },
    ) {
        Text(stringResource(R.string.delete_my_data_body), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        if (accountKeepsCopy) Text(stringResource(R.string.delete_my_data_account_stays), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        problem?.let {
            Text(
                stringResource(it.text),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = OttoTheme.type.strong,
                color = OttoTheme.colors.ink,
            )
        }
    }
}

@get:StringRes
private val DeletionEnd.Deleted.deletedText: Int
    get() = if (accountKeepsCopy) R.string.my_data_deleted_account_stays_body else when (server) {
        ServerPart.Deleted -> R.string.my_data_deleted_body
        ServerPart.NoInstallKnown -> R.string.my_data_deleted_on_phone_body
    }

@get:StringRes
private val DeletionEnd.NotDone.text: Int
    get() = when (this) {
        DeletionEnd.NotDone.CallRunning -> R.string.my_data_not_deleted_call
        DeletionEnd.NotDone.TokenUnreadable -> R.string.my_data_not_deleted_token
        DeletionEnd.NotDone.ServerNotReached -> R.string.my_data_not_deleted_server
        is DeletionEnd.NotDone.PhoneNotCleared -> when (server) {
            ServerPart.Deleted -> R.string.my_data_not_cleared_on_phone
            ServerPart.NoInstallKnown -> R.string.my_data_not_cleared_phone_only
        }
    }
