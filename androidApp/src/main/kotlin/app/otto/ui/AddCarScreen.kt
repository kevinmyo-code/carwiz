package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.model.Vin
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
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        QuietButton(stringResource(R.string.back), onBack)
        Text(stringResource(R.string.add_car_title), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.car_name)) },
            placeholder = { Text(stringResource(R.string.car_name_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
        )
        Section {
            SectionTitle(stringResource(R.string.vin))
            Muted(stringResource(R.string.vin_help))
            OutlinedTextField(
                value = vinText,
                onValueChange = { vinText = it },
                label = { Text(stringResource(R.string.vin)) },
                singleLine = true,
                isError = !vinOk,
                supportingText = if (vinOk) null else ({ Text(stringResource(R.string.vin_invalid)) }),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                textStyle = OttoTheme.type.code,
                modifier = Modifier.fillMaxWidth(),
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
