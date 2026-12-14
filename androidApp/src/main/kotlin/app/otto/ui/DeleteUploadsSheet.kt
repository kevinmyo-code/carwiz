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
import app.otto.theme.OttoTheme

@Composable
fun DeleteUploadsSheet(state: DeleteUploads, actions: DeleteDataActions) {
    when (state) {
        DeleteUploads.Closed -> Unit
        DeleteUploads.Deleted -> EndSheet(R.string.uploads_deleted_title, R.string.uploads_deleted_body, actions)
        DeleteUploads.DeletedWhenOnline -> EndSheet(R.string.uploads_deleted_later_title, R.string.uploads_deleted_later_body, actions)
        is DeleteUploads.Asking -> AskSheet(state.failed, deleting = false, actions)
        DeleteUploads.Deleting -> AskSheet(failed = false, deleting = true, actions)
    }
}

@Composable
private fun EndSheet(@StringRes title: Int, @StringRes body: Int, actions: DeleteDataActions) {
    Sheet(
        title = stringResource(title),
        onDismiss = actions.onClose,
        buttons = { MainButton(stringResource(R.string.done), actions.onClose, Modifier.weight(1f)) },
    ) {
        Text(stringResource(body), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
    }
}

@Composable
private fun AskSheet(failed: Boolean, deleting: Boolean, actions: DeleteDataActions) {
    val delete = when {
        deleting -> R.string.deleting_my_data
        failed -> R.string.try_again
        else -> R.string.delete
    }
    Sheet(
        title = stringResource(R.string.delete_uploads_title),
        onDismiss = { if (!deleting) actions.onClose() },
        buttons = {
            SecondButton(stringResource(R.string.cancel), actions.onClose, Modifier.weight(1f), enabled = !deleting)
            MainButton(stringResource(delete), actions.onDelete, Modifier.weight(1f), enabled = !deleting)
        },
    ) {
        Text(stringResource(R.string.delete_uploads_body), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        if (failed) {
            Text(
                stringResource(R.string.uploads_not_deleted),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = OttoTheme.type.strong,
                color = OttoTheme.colors.ink,
            )
        }
    }
}
