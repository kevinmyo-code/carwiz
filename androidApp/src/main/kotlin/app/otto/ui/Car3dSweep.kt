package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.otto.car3d.Car3dStage
import app.otto.car3d.StagePhase
import app.otto.garage.SavedCar
import app.otto.garage.model3d.CarPaint
import app.otto.garage.model3d.ReadyCar
import app.otto.garage.model3d.readyCar
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme

private val stageHeight = 200.dp

@Composable
fun CarScan(car: SavedCar) {
    val ready = remember(car.details) { car.readyCar }
    if (ready == null) DrawnScan() else Car3dSweep(ready, car.paint ?: CarPaint.UntilPicked)
}

@Composable
private fun Car3dSweep(car: ReadyCar, paint: CarPaint, modifier: Modifier = Modifier) {
    val stage = remember(car) { Car3dStage(car) }
    val light = OttoColors.Light
    LaunchedEffect(stage, stage.phase) {
        if (stage.phase == StagePhase.Ready) {
            stage.paint(paint)
            stage.sweep(light.scan.toArgb())
        }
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
