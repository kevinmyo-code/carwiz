package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoTheme

@Composable
fun CheckVinField(text: String, onChange: (String) -> Unit, help: String, isError: Boolean, modifier: Modifier = Modifier) {
    Field(
        text,
        onChange,
        modifier,
        label = stringResource(R.string.detail_vin),
        isError = isError,
        help = help,
        textStyle = OttoTheme.type.code,
        keyboardOptions = VIN_KEYS,
    )
}
