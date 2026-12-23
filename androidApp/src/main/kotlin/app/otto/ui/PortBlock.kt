package app.otto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.cartools.PortForCar
import app.otto.cartools.portFor
import app.otto.cartools.usualPortSpot
import app.otto.garage.SavedCar
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.AdapterPick
import app.otto.voice.AdapterPicks
import app.otto.voice.PortLocation
import app.otto.voice.PortReport

@Composable
fun PortBlock(car: SavedCar?, modifier: Modifier = Modifier) {
    val port = remember(car?.details) { car?.details?.let(::portFor) }
    Block(modifier, head = stringResource(R.string.port_head)) {
        Text(portWords(port), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
    }
}

@Composable
private fun portWords(port: PortForCar?): String = when (port) {
    null -> usualPortSpot
    is PortForCar.DetailsNeeded -> stringResource(R.string.port_usual, PortReport.USUAL_SPOT)
    is PortForCar.LookedUp -> when (val location = port.location) {
        is PortLocation.Found -> stringResource(R.string.port_found, port.vehicle.spoken, location.where)
        is PortLocation.NoObd2Port -> stringResource(R.string.port_not_standard, location.instead)
        PortLocation.NotInTable -> stringResource(R.string.port_not_checked, PortReport.USUAL_SPOT)
    }
}

@Composable
fun AdapterPicksBlock(modifier: Modifier = Modifier) {
    ListBlock(modifier, head = stringResource(R.string.adapters_that_work)) {
        Ruled(AdapterPicks.proposed) { PickRow(it) }
        Rule()
        Muted(stringResource(R.string.adapters_note, AdapterPicks.PRICES_READ), Modifier.padding(vertical = OttoSpace.row))
    }
}

@Composable
private fun PickRow(pick: AdapterPick) {
    val links = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(top = OttoSpace.row, bottom = OttoSpace.near)) {
        Text(pick.name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Muted(stringResource(R.string.adapters_price, pick.dollars, pick.note))
        QuietButton(stringResource(R.string.card_view_on_amazon), { links.openUri(pick.listing) }, Modifier.wordsAtStart())
    }
}
