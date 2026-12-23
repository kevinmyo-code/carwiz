package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.otto.R
import app.otto.car3d.Car3dStage
import app.otto.car3d.StagePhase
import app.otto.garage.CarPart
import app.otto.garage.CarSide
import app.otto.garage.PartHistory
import app.otto.garage.SavedCar
import app.otto.garage.model3d.Car3dModel
import app.otto.garage.model3d.CarSpot
import app.otto.garage.model3d.dueSpots
import app.otto.garage.partHistory
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock

private const val PART_SHARE = 0.5f
private val SMALLEST_SIDE_TEXT = 13.sp

@Composable
fun Car3dParts(model: Car3dModel, car: SavedCar, units: Units, modifier: Modifier = Modifier) {
    var tries by remember(model) { mutableIntStateOf(0) }
    val stage = remember(model, tries) { Car3dStage(model) }
    val histories = remember(car) { Clock.System.now().let { now -> CarPart.entries.associateWith { car.partHistory(it, now) } } }
    val due = remember(model, car) { car.dueSpots(model, Clock.System.now()) }
    LaunchedEffect(stage, stage.phase, due) {
        if (stage.phase == StagePhase.Ready) stage.markDue(due)
    }
    Column(modifier.fillMaxWidth().padding(bottom = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
        when (val phase = stage.phase) {
            is StagePhase.Failed -> StageFailed(phase, onRetry = { tries++ })
            StagePhase.Loading, StagePhase.Ready -> {
                Stage(stage, Modifier.weight(1f))
                SideButtons(stage::look, Modifier.padding(horizontal = OttoSpace.row))
                SpotBlock(stage.tapped, histories, units, Modifier.weight(PART_SHARE).padding(horizontal = OttoSpace.row))
            }
        }
    }
}

@Composable
private fun Stage(stage: Car3dStage, modifier: Modifier) {
    val light = OttoColors.Light
    Box(modifier.fillMaxWidth().clipToBounds().background(light.page), contentAlignment = Alignment.Center) {
        key(stage) {
            AndroidView(factory = { stage.open(it, light.page.toArgb()) }, modifier = Modifier.fillMaxSize(), onRelease = stage::close)
        }
        if (stage.phase == StagePhase.Loading) Text(stringResource(R.string.car_3d_loading), style = OttoTheme.type.body, color = light.muted)
    }
}

@Composable
private fun StageFailed(failed: StagePhase.Failed, onRetry: () -> Unit) {
    Note(stringResource(R.string.car_3d_failed), failed.why ?: stringResource(R.string.car_3d_viewer_stopped))
    SecondButton(stringResource(R.string.try_again), onRetry, Modifier.padding(horizontal = OttoSpace.section))
}

@Composable
private fun SideButtons(onLook: (CarSide) -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        CarSide.entries.forEach { side ->
            Box(
                Modifier
                    .weight(1f)
                    .height(OttoSize.button)
                    .clip(OttoTheme.shapes.button)
                    .background(OttoTheme.colors.card)
                    .clickable(role = Role.Button) { onLook(side) },
                contentAlignment = Alignment.Center,
            ) {
                FittedLine(
                    stringResource(sideName(side)),
                    OttoTheme.type.button.copy(color = OttoTheme.colors.ink),
                    smallest = SMALLEST_SIDE_TEXT,
                    Modifier.padding(horizontal = OttoSpace.tight),
                )
            }
        }
    }
}

@StringRes
private fun sideName(side: CarSide): Int = when (side) {
    CarSide.Front -> R.string.car_3d_view_front
    CarSide.Driver -> R.string.car_3d_view_driver
    CarSide.Back -> R.string.car_3d_view_back
    CarSide.Passenger -> R.string.car_3d_view_passenger
}

@Composable
private fun SpotBlock(spot: CarSpot?, histories: Map<CarPart, PartHistory>, units: Units, modifier: Modifier) {
    Box(modifier.fillMaxWidth().clip(OttoTheme.shapes.card).background(OttoTheme.colors.card)) {
        key(spot) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = OttoSpace.block, vertical = OttoSpace.row)) {
                if (spot == null) {
                    Text(stringResource(R.string.car_3d_hint), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                } else {
                    Text(stringResource(spot.label), style = OttoTheme.type.subtitle, color = OttoTheme.colors.ink)
                    SpotHistory(histories.getValue(spot.part), units)
                }
            }
        }
    }
}

@Composable
private fun SpotHistory(history: PartHistory, units: Units) {
    Ruled(history.due) { ServiceDueRow(it, units) }
    if (history.due.isNotEmpty() && history.done.isNotEmpty()) Rule()
    Ruled(history.done) { LogRow(doneText(it.done), workText(it.work), it.mileage, units) }
    if (history.due.isEmpty() && history.done.isEmpty()) Muted(stringResource(R.string.service_no_record))
}
