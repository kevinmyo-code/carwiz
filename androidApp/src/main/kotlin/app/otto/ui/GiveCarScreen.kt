package app.otto.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.garage.Giving
import app.otto.garage.HandoverDesk
import app.otto.garage.SavedCar
import app.otto.garage.SendState
import app.otto.garage.TransferRefusal
import app.otto.model.CarId
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class GiveActions(
    val giving: StateFlow<Giving?>,
    val onLook: () -> Unit,
    val onMake: () -> Unit,
    val onSend: (address: String) -> Unit,
    val onCancel: () -> Unit,
    val onDelete: (() -> Unit)?,
)

@Composable
fun rememberGiveActions(desk: HandoverDesk, car: SavedCar, onDelete: (() -> Unit)?): GiveActions {
    val context = LocalContext.current
    val resources = LocalResources.current
    val title = stringResource(R.string.give_send)
    val model = carModel(car)
    return remember(desk, car.id, model, onDelete, resources) {
        GiveActions(
            giving = desk.giving,
            onLook = { desk.look(car.id) },
            onMake = { desk.send(car.id) },
            onSend = { address ->
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, resources.getString(R.string.give_message, model, address))
                context.startActivity(Intent.createChooser(send, title))
            },
            onCancel = { desk.cancel(car.id) },
            onDelete = onDelete,
        )
    }
}

@Composable
fun GiveCarRoute(car: SavedCar, synced: Boolean, actions: GiveActions, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val giving by actions.giving.collectAsStateWithLifecycle()
    LaunchedEffect(car.id) { actions.onLook() }
    GiveCarScreen(car.name, giving?.takeIf { it.car == car.id } ?: Giving(car.id), synced, actions, onBack, modifier)
}

@Composable
fun GiveCarScreen(carName: String, giving: Giving, synced: Boolean, actions: GiveActions, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var deleting by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.give_car), line = carName)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            when (val state = giving.state) {
                is SendState.Waiting -> StandingBlock(stringResource(R.string.give_waiting), stringResource(R.string.give_until, dayAndTimeText(state.until)))
                SendState.Taken -> StandingBlock(stringResource(R.string.give_taken), stringResource(R.string.give_taken_line))
                SendState.Received -> StandingBlock(stringResource(R.string.give_received), stringResource(R.string.give_received_line))
                SendState.NotSent, is SendState.Refused, null -> Muted(stringResource(R.string.give_intro), Modifier.padding(horizontal = OttoSpace.row))
            }
            if (giving.state != SendState.Received) WhatMoves()
            else if (actions.onDelete == null) Muted(stringResource(R.string.garage_locked_in_call), Modifier.padding(horizontal = OttoSpace.row))
        }
        Foot {
            giving.failed?.let { Text(stringResource(failure(it)), Modifier.padding(bottom = OttoSpace.near), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
            CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                GiveButtons(giving, actions, onDelete = { deleting = true })
            }
        }
    }
    if (deleting && actions.onDelete != null) {
        DeleteSheet(
            title = stringResource(R.string.delete_car_title, carName),
            body = stringResource(R.string.delete_car_body),
            onDelete = actions.onDelete,
            onDismiss = { deleting = false },
            secondBody = stringResource(R.string.delete_on_all_phones).takeIf { synced },
        )
    }
}

@Composable
private fun StandingBlock(head: String, line: String) {
    Block {
        Text(head, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Muted(line)
    }
}

@Composable
private fun WhatMoves() {
    Block(head = stringResource(R.string.give_moves)) {
        listOf(R.string.give_moves_car, R.string.give_moves_scans, R.string.give_moves_work).forEach { Text(stringResource(it), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
    }
    Block(head = stringResource(R.string.give_stays)) {
        listOf(R.string.give_stays_you, R.string.give_stays_details, R.string.give_stays_otto).forEach { Text(stringResource(it), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
    }
    Muted(stringResource(R.string.give_care), Modifier.padding(horizontal = OttoSpace.row))
    Muted(stringResource(R.string.give_server), Modifier.padding(horizontal = OttoSpace.row))
}

@Composable
private fun GiveButtons(giving: Giving, actions: GiveActions, onDelete: () -> Unit) {
    val wide = Modifier.fillMaxWidth()
    when (val state = giving.state) {
        is SendState.Waiting -> {
            MainButton(stringResource(R.string.give_send), { actions.onSend(state.address) }, wide, enabled = !giving.busy)
            SecondButton(stringResource(R.string.give_cancel), actions.onCancel, wide.padding(top = OttoSpace.near), enabled = !giving.busy)
        }
        SendState.Taken -> MainButton(stringResource(R.string.give_check), actions.onLook, wide, enabled = !giving.busy)
        SendState.Received -> MainButton(stringResource(R.string.give_delete), onDelete, wide, enabled = actions.onDelete != null)
        SendState.NotSent, is SendState.Refused -> MainButton(stringResource(if (giving.busy) R.string.give_busy else R.string.give_make), actions.onMake, wide, enabled = !giving.busy)
        null -> if (giving.busy) MainButton(stringResource(R.string.give_busy), {}, wide, enabled = false) else MainButton(stringResource(R.string.take_try_again), actions.onLook, wide)
    }
}

private fun failure(why: TransferRefusal): Int = when (why) {
    TransferRefusal.TooMany -> R.string.give_too_many
    TransferRefusal.Gone, TransferRefusal.Taken, TransferRefusal.Own, TransferRefusal.NoAnswer -> R.string.give_no_answer
}

@PreviewLightDark
@Composable
private fun GiveCarPreview() {
    OttoTheme {
        GiveCarScreen(
            "Daily driver",
            Giving(CarId("car"), SendState.NotSent, busy = false),
            synced = false,
            GiveActions(MutableStateFlow(null), {}, {}, {}, {}, {}),
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
