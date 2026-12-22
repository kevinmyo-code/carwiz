package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoSpace

private val BUTTONS_NEED = 340.dp

@Composable
fun CodesButtons(onScan: () -> Unit, onClear: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val scan = stringResource(R.string.scan_codes)
    val clear = stringResource(R.string.clear_codes)
    val gap = Arrangement.spacedBy(OttoSpace.apart)
    if (onClear != null && pairsFit(BUTTONS_NEED)) {
        Row(modifier.fillMaxWidth(), horizontalArrangement = gap) {
            ScanButton(scan, onScan, Modifier.weight(1f), enabled)
            MainButton(clear, onClear, Modifier.weight(1f), enabled)
        }
    } else {
        Column(modifier.fillMaxWidth(), verticalArrangement = gap) {
            ScanButton(scan, onScan, Modifier.fillMaxWidth(), enabled)
            onClear?.let { MainButton(clear, it, Modifier.fillMaxWidth(), enabled) }
        }
    }
}
