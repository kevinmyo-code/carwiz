package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.otto.R
import app.otto.model.CarId
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.HandMemory

@Composable
fun RememberSheet(carNames: Map<CarId, String>, learn: (String, CarId?, (HandMemory) -> Unit) -> Unit, onSaved: () -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var about by rememberSaveable { mutableStateOf<String?>(null) }
    val car = carNames.keys.firstOrNull { it.value == about }
    var notSaved by remember(text, car) { mutableStateOf<HandMemory?>(null) }
    Sheet(
        title = stringResource(R.string.remember_add),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(
                stringResource(R.string.save),
                { learn(text, car) { end -> if (end == HandMemory.Saved) onSaved() else notSaved = end } },
                Modifier.weight(1f),
                enabled = text.isNotBlank(),
            )
        },
    ) {
        Field(
            text,
            { text = it },
            label = stringResource(R.string.remember_what),
            singleLine = false,
            isError = notSaved is HandMemory.Refused,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        notSaved?.let { NotSavedLine(it) }
        if (carNames.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                Text(stringResource(R.string.remember_about), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
                FilterChips(listOf(null) + carNames.keys, car, { it?.let(carNames::getValue) ?: stringResource(R.string.remember_about_you) }, { about = it?.value })
            }
        }
    }
}
