package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun NotOwnCarBlocks(car: HomeCar, scan: ScanState, units: Units, callLive: Boolean, checkActions: CarCheckActions) {
    when (car) {
        is HomeCar.Another -> CarCheckBlocks(car.check, scan, units, callLive, checkActions)
        else -> PlainCarBlock(stringResource(R.string.home_no_car), stringResource(R.string.home_no_car_line))
    }
}

@Composable
private fun PlainCarBlock(title: String, line: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(OttoTheme.colors.card, OttoTheme.shapes.card)
            .padding(horizontal = OttoSize.statusSides, vertical = OttoSpace.block),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.tight),
    ) {
        Text(title, style = OttoTheme.type.subtitle, color = OttoTheme.colors.ink)
        Text(line, style = OttoTheme.type.body, color = OttoTheme.colors.muted)
    }
}
