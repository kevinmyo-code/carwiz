package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R

@Composable
fun RenameSheet(current: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    Sheet(
        title = stringResource(R.string.rename_title),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.save), { onRename(name.trim()) }, Modifier.weight(1f), enabled = name.isNotBlank())
        },
    ) {
        Field(name, { name = it }, label = stringResource(R.string.car_name))
    }
}
