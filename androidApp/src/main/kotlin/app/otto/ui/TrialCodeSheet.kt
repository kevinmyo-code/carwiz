package app.otto.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.otto.R

@Composable
fun TrialCodeSheet(onTry: (String) -> Boolean, onDismiss: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    Sheet(
        title = stringResource(R.string.trial_code_title),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(
                stringResource(R.string.trial_code_open),
                { if (onTry(typed)) onDismiss() else wrong = true },
                Modifier.weight(1f),
                enabled = typed.isNotBlank(),
            )
        },
    ) {
        Field(
            typed,
            {
                typed = it
                wrong = false
            },
            label = stringResource(R.string.trial_code),
            isError = wrong,
            help = if (wrong) stringResource(R.string.trial_code_wrong) else null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
        )
    }
}
