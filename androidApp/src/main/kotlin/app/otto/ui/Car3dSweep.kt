package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.car3d.Car3dStage
import app.otto.car3d.StagePhase
import app.otto.garage.model3d.Car3dModel
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.Car3dState
import app.otto.model.CarId
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme

private val stageHeight = 200.dp

@Composable
fun CarScan(car: CarId, models: Car3dShelf) {
    val states by models.states.collectAsStateWithLifecycle()
    LaunchedEffect(models, car) { models.load(car) }
    when (val state = states[car]) {
        is Car3dState.Shown -> Car3dSweep(state.model)
        else -> DrawnScan()
    }
}

@Composable
fun Car3dSweep(model: Car3dModel, modifier: Modifier = Modifier) {
    val stage = remember(model) { Car3dStage(model) }
    val light = OttoColors.Light
    LaunchedEffect(stage, stage.phase) {
        if (stage.phase == StagePhase.Ready) stage.sweep(light.scan.toArgb())
    }
    val ready = stage.phase == StagePhase.Ready
    Box(modifier.fillMaxWidth()) {
        if (stage.phase !is StagePhase.Failed) {
            AndroidView(
                factory = { stage.open(it, light.page.toArgb()) },
                modifier = Modifier.fillMaxWidth().height(stageHeight).clip(OttoTheme.shapes.card).background(light.page).alpha(if (ready) 1f else 0f),
                onRelease = stage::close,
            )
        }
        if (ready) Box(Modifier.matchParentSize().pointerInput(Unit) {}) else DrawnScan()
    }
}
