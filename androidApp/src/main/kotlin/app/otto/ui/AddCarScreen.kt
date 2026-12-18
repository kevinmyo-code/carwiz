package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.otto.R
import app.otto.model.Vin
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun AddCarScreen(onSave: (String, Vin?) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf("") }
    var vinText by rememberSaveable { mutableStateOf("") }
    val vin = Vin.parse(vinText.trim().uppercase())
    val vinOk = vinText.isBlank() || vin != null
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = OttoSpace.row, vertical = OttoSpace.section),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
    ) {
        QuietButton(stringResource(R.string.back), onBack)
        Text(stringResource(R.string.add_car_title), Modifier.padding(horizontal = OttoSpace.row), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
        Block {
            Field(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.car_name),
                placeholder = stringResource(R.string.car_name_hint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Field(
                value = vinText,
                onValueChange = { vinText = it },
                label = stringResource(R.string.vin),
                isError = !vinOk,
                help = stringResource(if (vinOk) R.string.vin_help else R.string.vin_invalid),
                textStyle = OttoTheme.type.code,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            )
        }
        MainButton(
            stringResource(R.string.save_car),
            { onSave(name.trim(), vin) },
            Modifier.fillMaxWidth(),
            enabled = name.isNotBlank() && vinOk,
        )
    }
}
