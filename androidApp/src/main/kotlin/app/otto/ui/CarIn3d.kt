package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.car3d.Car3dStage
import app.otto.car3d.StagePhase
import app.otto.garage.SavedCar
import app.otto.garage.model3d.Car3dModel
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.Car3dState
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.model3d.CarSpot
import app.otto.garage.partHistory
import app.otto.theme.OttoColors
import kotlin.time.Clock

class CarIn3d(val state: Car3dState, val build: CarBuildProgress?, val due: Set<CarSpot>, val onOpen: () -> Unit) {
    val model: Car3dModel? get() = (state as? Car3dState.Shown)?.model
}

@Composable
fun rememberCarIn3d(car: SavedCar, models: Car3dShelf, onOpen: () -> Unit): CarIn3d {
    val states by models.states.collectAsStateWithLifecycle()
    val builds by models.progress.collectAsStateWithLifecycle()
    LaunchedEffect(models, car.id) { models.load(car.id) }
    val state = states[car.id] ?: Car3dState.Loading
    val due = remember(car, state) { (state as? Car3dState.Shown)?.let { car.dueSpots(it.model) }.orEmpty() }
    return CarIn3d(state, builds[car.id], due, onOpen)
}

fun SavedCar.dueSpots(model: Car3dModel): Set<CarSpot> {
    val now = Clock.System.now()
    return model.spots.filter { spot -> partHistory(spot.part, now).due.any { it.needsWork() } }.toSet()
}

@Composable
fun CarTurntable(car: String, model: Car3dModel, due: Set<CarSpot>, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val stage = remember(model) { Car3dStage(model) }
    val ready = stage.phase == StagePhase.Ready
    LaunchedEffect(stage, ready) { if (ready) stage.rest() }
    LaunchedEffect(stage, ready, due) { if (ready) stage.markDue(due) }
    KeptWhileScrolledAway()
    if (stage.phase is StagePhase.Failed) return
    Box(modifier) {
        val page = OttoColors.Light.page
        AndroidView(
            factory = { stage.open(it, page.toArgb()) },
            modifier = Modifier.fillMaxSize().alpha(if (ready) 1f else 0f).background(page),
            onRelease = stage::close,
        )
        if (ready) TurnAndTap(stringResource(R.string.car_3d_of, car), stage::turn, onOpen, Modifier.matchParentSize())
    }
}

@Composable
private fun TurnAndTap(description: String, onTurn: (acrossDp: Float) -> Unit, onOpen: () -> Unit, modifier: Modifier) {
    val density = LocalDensity.current.density
    Box(
        modifier
            .draggable(rememberDraggableState { onTurn(it / density) }, Orientation.Horizontal)
            .clickable(interactionSource = null, indication = null, onClickLabel = stringResource(R.string.car_3d_open), role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = description },
    )
}

@Composable
private fun KeptWhileScrolledAway() {
    val list = LocalPinnableContainer.current
    DisposableEffect(list) {
        val pin = list?.pin()
        onDispose { pin?.release() }
    }
}
