package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun SwitchCarBlock(car: String, onSwitch: () -> Unit, modifier: Modifier = Modifier) {
    Block(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
            Text(stringResource(R.string.adapter_in_car, car), Modifier.weight(1f), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            MainButton(stringResource(R.string.switch_car), onSwitch)
        }
    }
}

@PreviewLightDark
@Composable
private fun SwitchCarPreview() {
    OttoTheme { SwitchCarBlock("Weekend truck", onSwitch = {}) }
}
