package app.otto.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoTheme

@Composable
fun DeleteSheet(title: String, body: String, onDelete: () -> Unit, onDismiss: () -> Unit) {
    Sheet(
        title = title,
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.delete), onDelete, Modifier.weight(1f))
        },
    ) {
        Text(body, style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
    }
}
