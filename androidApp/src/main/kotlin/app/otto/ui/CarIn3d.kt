package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import app.otto.R
import app.otto.car3d.Car3dStage
import app.otto.car3d.StagePhase
import app.otto.garage.PartHistory
import app.otto.garage.SavedCar
import app.otto.garage.model3d.CarPaint
import app.otto.garage.model3d.CarSpot
import app.otto.garage.model3d.ReadyCar
import app.otto.garage.model3d.dueSpots
import app.otto.garage.model3d.readyCar
import app.otto.garage.partHistory
import app.otto.theme.OttoColors
import kotlin.time.Clock

class CarIn3d(
    val ready: ReadyCar,
    val paint: CarPaint?,
    val photoInstead: Boolean,
    val due: Set<CarSpot>,
    val historyOf: (CarSpot) -> PartHistory,
    val onPaint: (CarPaint) -> Unit,
    val onPhotoInstead: (Boolean) -> Unit,
)

@Composable
fun rememberCarIn3d(car: SavedCar, onPaint: (CarPaint) -> Unit, onPhotoInstead: (Boolean) -> Unit): CarIn3d? {
    val ready = remember(car.details) { car.readyCar } ?: return null
    return CarIn3d(
        ready,
        car.paint,
        car.photoInstead,
        due = remember(car) { car.dueSpots(Clock.System.now()) },
        historyOf = { car.partHistory(it.part, Clock.System.now()) },
        onPaint = onPaint,
        onPhotoInstead = onPhotoInstead,
    )
}

@Composable
fun CarTurntable(car: String, stage: Car3dStage, paint: CarPaint, due: Set<CarSpot>, modifier: Modifier = Modifier) {
    val ready = stage.phase == StagePhase.Ready
    LaunchedEffect(stage, ready, paint) { if (ready) stage.paint(paint) }
    LaunchedEffect(stage, ready, due) { if (ready) stage.markDue(due) }
    KeptWhileScrolledAway()
    val page = OttoColors.Light.page
    Box(modifier.background(page)) {
        key(stage) {
            AndroidView(
                factory = { stage.open(it, page.toArgb()) },
                modifier = Modifier.fillMaxSize().alpha(if (ready) 1f else 0f),
                onRelease = stage::close,
            )
        }
        if (ready) Hands(stringResource(R.string.car_3d_of, car), stage, Modifier.matchParentSize())
    }
}

@Composable
private fun Hands(description: String, stage: Car3dStage, modifier: Modifier) {
    val parts = CarSpot.entries.map { spot ->
        CustomAccessibilityAction(stringResource(spot.label)) {
            stage.choose(spot)
            true
        }
    }
    Box(
        modifier
            .pointerInput(stage) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom == 1f) stage.turn(pan.x / density, pan.y / density) else stage.zoom(zoom)
                }
            }
            .pointerInput(stage) { detectTapGestures { stage.tap(it.x / density, it.y / density) } }
            .semantics {
                contentDescription = description
                role = Role.Image
                customActions = parts
            },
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
