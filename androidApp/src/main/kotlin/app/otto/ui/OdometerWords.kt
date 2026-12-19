package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units

private class SourceWords(@StringRes val withMiles: Int, @StringRes val withDay: Int)

private fun words(source: OdometerSource): SourceWords = when (source) {
    OdometerSource.Car -> SourceWords(R.string.maintenance_odometer_from_car, R.string.odometer_from_car_on)
    OdometerSource.Told -> SourceWords(R.string.maintenance_odometer_told, R.string.odometer_told_on)
}

@Composable
fun distanceText(miles: Miles, units: Units): String = stringResource(R.string.odometer_reading, units.distance.fromMiles(miles), units.distance.symbol)

@Composable
fun odometerLine(reading: OdometerReading?, units: Units): String =
    reading?.let { stringResource(words(it.source).withMiles, distanceText(it.miles, units)) } ?: stringResource(R.string.maintenance_odometer_unknown)

@Composable
fun odometerSourceLine(reading: OdometerReading): String = stringResource(words(reading.source).withDay, dayText(reading.at))
