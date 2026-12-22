package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.otto.R
import app.otto.garage.TypedVin
import app.otto.model.Vin
import app.otto.theme.OttoTheme

class VinActions(val read: (String) -> TypedVin, val onType: (String) -> Unit)

val VIN_KEYS = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii)

@Composable
fun VinSheet(current: Vin?, actions: VinActions, onDismiss: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf(current?.value.orEmpty()) }
    val read = actions.read(typed)
    Sheet(
        title = stringResource(if (current == null) R.string.vin_type else R.string.vin_change),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(
                stringResource(R.string.save),
                {
                    actions.onType(typed)
                    onDismiss()
                },
                Modifier.weight(1f),
                enabled = read is TypedVin.Ready,
            )
        },
    ) {
        Field(
            typed,
            { typed = it },
            label = stringResource(R.string.detail_vin),
            isError = read == TypedVin.NotAVin || read == TypedVin.InGarage,
            help = stringResource(vinHelp(read)),
            textStyle = OttoTheme.type.code,
            keyboardOptions = VIN_KEYS,
        )
    }
}

@StringRes
private fun vinHelp(read: TypedVin): Int = when (read) {
    TypedVin.Empty, is TypedVin.Ready -> R.string.vin_help
    TypedVin.NotAVin -> R.string.vin_invalid
    TypedVin.InGarage -> R.string.vin_in_garage
}
