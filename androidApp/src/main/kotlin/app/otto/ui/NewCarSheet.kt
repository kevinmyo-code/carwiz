package app.otto.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.model.Vin
import app.otto.theme.OttoTheme

@Composable
fun NewCarSheet(vin: Vin?, onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    Sheet(
        title = stringResource(R.string.new_car_title),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.not_now), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.add), { onAdd(name.trim()) }, Modifier.weight(1f), enabled = name.isNotBlank())
        },
    ) {
        Text(
            vin?.let { stringResource(R.string.new_car_body, it.value) } ?: stringResource(R.string.new_car_body_no_vin),
            style = OttoTheme.type.lead,
            color = OttoTheme.colors.ink,
        )
        Field(name, { name = it }, label = stringResource(R.string.car_name))
    }
}
