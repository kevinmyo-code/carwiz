package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.reportsNoOdometer
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.model.isOld
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock

@Composable
fun OdometerBlock(car: SavedCar, units: Units, onUpdate: () -> Unit) {
    val reading = car.odometers.current
    Block(head = stringResource(R.string.detail_odometer)) {
        when {
            reading == null -> {
                Text(stringResource(if (car.reportsNoOdometer) R.string.odometer_not_reported else R.string.odometer_not_known), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                SecondButton(stringResource(R.string.odometer_add), onUpdate, Modifier.fillMaxWidth())
            }
            reading.isOld(Clock.System.now()) -> Banner(
                title = stringResource(R.string.odometer_old, distanceText(reading.miles, units)),
                line = odometerSourceLine(reading),
                actions = { MainButton(stringResource(R.string.odometer_update), onUpdate) },
            )
            else -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OttoSpace.row), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(readingText(reading, units), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
                        Muted(odometerSourceLine(reading))
                    }
                    SecondButton(stringResource(R.string.odometer_update), onUpdate)
                }
                car.odometers.conflict?.let { Muted(stringResource(R.string.odometer_car_wins, distanceText(it.told.miles, units))) }
                if (reading.source == OdometerSource.Estimated) Muted(stringResource(R.string.odometer_estimated_why))
            }
        }
    }
}
