package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.CarToTake
import app.otto.garage.TakeEnd
import app.otto.garage.Taking
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

class TakeActions(val onAdd: (() -> Unit)?, val onTryAgain: () -> Unit, val onClose: () -> Unit)

@Composable
fun TakeCarScreen(taking: Taking?, units: Units, nameOf: (CarId) -> String?, actions: TakeActions, modifier: Modifier = Modifier) {
    Column(modifier) {
        TopBar(actions.onClose)
        ScreenTitle(stringResource(R.string.take_title))
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            when (taking) {
                is Taking.Offered -> OfferedCar(taking.offered, units, nameOf)
                is Taking.Ended -> Block {
                    Text(stringResource(taking.why.words.head), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
                    Text(stringResource(taking.why.words.line), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                }
                Taking.Opening -> Muted(stringResource(R.string.take_opening), Modifier.padding(horizontal = OttoSpace.row))
                is Taking.Added -> Muted(stringResource(R.string.take_added), Modifier.padding(horizontal = OttoSpace.row))
                null -> Unit
            }
        }
        Foot { CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) { TakeButtons(taking, actions) } }
    }
}

@Composable
private fun OfferedCar(offered: CarToTake, units: Units, nameOf: (CarId) -> String?) {
    val car = offered.car
    val body = OttoTheme.type.body
    val ink = OttoTheme.colors.ink
    Muted(stringResource(R.string.take_intro), Modifier.padding(horizontal = OttoSpace.row))
    Block {
        Text(carModel(car), style = OttoTheme.type.heading, color = ink)
        Text(car.vin?.let { stringResource(R.string.share_vin, it.value) } ?: stringResource(R.string.take_no_vin), style = body, color = ink)
        car.odometers.lastRead?.let { Text(mileageLine(it, units), style = body, color = ink) }
        Text(
            car.scans.firstOrNull()?.let { pluralStringResource(R.plurals.share_scans, car.scans.size, car.scans.size, dayText(it.at)) } ?: stringResource(R.string.share_no_scans),
            style = body,
            color = ink,
        )
        val entries = car.maintenance.entries.size
        Text(pluralStringResource(R.plurals.take_entries, entries, entries), style = body, color = ink)
        Muted(stringResource(if (offered.sellerAppConfirmed) R.string.take_real else R.string.take_not_confirmed, dayText(offered.sentAt)))
    }
    offered.joins?.let(nameOf)?.let { Text(stringResource(R.string.take_joins, it), Modifier.padding(horizontal = OttoSpace.row), style = body, color = ink) }
    Muted(stringResource(R.string.take_compare), Modifier.padding(horizontal = OttoSpace.row))
}

@Composable
private fun TakeButtons(taking: Taking?, actions: TakeActions) {
    val wide = Modifier.fillMaxWidth()
    when (taking) {
        is Taking.Offered -> {
            if (taking.failed) Text(stringResource(R.string.give_no_answer), Modifier.padding(bottom = OttoSpace.near), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
            val add = if (taking.offered.joins == null) R.string.take_add else R.string.take_add_history
            if (actions.onAdd == null) Text(stringResource(R.string.take_after_call), Modifier.padding(bottom = OttoSpace.near), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
            MainButton(stringResource(if (taking.adding) R.string.take_adding else add), actions.onAdd ?: {}, wide, enabled = actions.onAdd != null && !taking.adding)
            SecondButton(stringResource(R.string.take_not_now), actions.onClose, wide.padding(top = OttoSpace.near), enabled = !taking.adding)
        }
        is Taking.Ended -> {
            if (taking.why == TakeEnd.NoAnswer) MainButton(stringResource(R.string.take_try_again), actions.onTryAgain, wide.padding(bottom = OttoSpace.near))
            SecondButton(stringResource(R.string.take_close), actions.onClose, wide)
        }
        Taking.Opening, is Taking.Added, null -> SecondButton(stringResource(R.string.take_close), actions.onClose, wide)
    }
}

private class EndWords(val head: Int, val line: Int)

private val TakeEnd.words: EndWords
    get() = when (this) {
        TakeEnd.Gone -> EndWords(R.string.take_gone, R.string.take_gone_line)
        TakeEnd.Taken -> EndWords(R.string.take_taken, R.string.take_taken_line)
        TakeEnd.Own -> EndWords(R.string.take_own, R.string.take_own_line)
        TakeEnd.NoAnswer -> EndWords(R.string.take_offline, R.string.take_offline_line)
        TakeEnd.Unreadable -> EndWords(R.string.take_unreadable, R.string.take_unreadable_line)
    }
