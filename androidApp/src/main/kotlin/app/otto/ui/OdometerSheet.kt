package app.otto.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import app.otto.R
import app.otto.garage.OdometerFormRead
import app.otto.garage.readOdometerForm
import app.otto.model.Miles
import app.otto.model.OdometerCheck
import app.otto.model.OdometerReading
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.time.Clock

@Composable
fun OdometerSheet(last: OdometerReading?, units: Units, onSave: (Miles) -> Unit, onDismiss: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    val read = readOdometerForm(typed, last, units, Clock.System.now())
    Sheet(
        label = stringResource(R.string.detail_odometer),
        title = stringResource(R.string.odometer_sheet_title),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.odometer_not_now), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.save), { (read as? OdometerFormRead.Ready)?.let { onSave(it.miles) } }, Modifier.weight(1f), enabled = read is OdometerFormRead.Ready)
        },
    ) {
        Text(stringResource(R.string.odometer_sheet_why), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        Field(
            typed,
            { typed = it },
            label = stringResource(R.string.detail_odometer),
            isError = read is OdometerFormRead.Wrong,
            help = help(read),
            unit = units.distance.symbol,
            textStyle = OttoTheme.type.figure,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        last?.let { Muted(stringResource(R.string.odometer_last, odometerLine(it, units))) }
    }
}

@Composable
private fun help(read: OdometerFormRead): String? = when (read) {
    OdometerFormRead.Empty -> null
    OdometerFormRead.Wrong -> stringResource(R.string.odometer_wrong)
    is OdometerFormRead.Ready -> when (read.check) {
        OdometerCheck.Plausible, OdometerCheck.FirstReadingTooHigh -> null
        is OdometerCheck.FarBelowLast -> stringResource(R.string.odometer_far_below)
        is OdometerCheck.TooFarAboveLast -> stringResource(R.string.odometer_far_above)
    }
}
