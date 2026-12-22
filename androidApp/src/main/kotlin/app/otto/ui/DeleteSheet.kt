package app.otto.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoTheme

@Composable
fun DeleteSheet(
    title: String,
    body: String?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    action: String = stringResource(R.string.delete),
    label: String? = null,
    keep: String = stringResource(R.string.cancel),
    secondBody: String? = null,
) {
    Sheet(
        title = title,
        label = label,
        onDismiss = onDismiss,
        buttons = {
            SecondButton(keep, onDismiss, Modifier.weight(1f))
            MainButton(action, onDelete, Modifier.weight(1f))
        },
    ) {
        body?.let { Text(it, style = OttoTheme.type.lead, color = OttoTheme.colors.ink) }
        secondBody?.let { Text(it, style = OttoTheme.type.lead, color = OttoTheme.colors.ink) }
    }
}
