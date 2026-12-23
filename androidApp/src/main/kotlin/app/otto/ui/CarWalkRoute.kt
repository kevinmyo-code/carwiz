package app.otto.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.garage.SavedCar
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.needsNewPhotos
import app.otto.garage.walk.CarWalking
import app.otto.garage.walk.WalkPhase
import app.otto.garage.walk.WalkTrouble
import app.otto.walk.WalkGear
import kotlinx.coroutines.launch

@Composable
fun CarWalkRoute(car: SavedCar, viewModel: CarWalking, models: Car3dShelf, gear: WalkGear, onBuild: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val phase by viewModel.phase.collectAsStateWithLifecycle()
    val walk by viewModel.walk.collectAsStateWithLifecycle()
    val builds by models.progress.collectAsStateWithLifecycle()
    val bearing = viewModel.bearing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val askForCamera = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        if (granted) viewModel.start() else viewModel.rest(WalkTrouble.CameraRefused)
    }
    LaunchedEffect(viewModel, car.id) { viewModel.open(car.id) }
    if (phase is WalkPhase.CameraOn) RunGear(viewModel, gear)
    CarWalkScreen(
        car.name,
        phase,
        walk,
        badPhotos = builds[car.id]?.takeIf { it.needsNewPhotos },
        bearing = { bearing.value },
        picture = { gear.camera.Picture(it) },
        actions = CarWalkActions(
            onStart = {
                when {
                    !gear.motion.isOnThisPhone -> viewModel.rest(WalkTrouble.NoSensors)
                    context.cameraAllowed() -> viewModel.start()
                    else -> askForCamera.launch(Manifest.permission.CAMERA)
                }
            },
            onInFront = viewModel::standsInFront,
            onStartLap = viewModel::startLap,
            onFinish = viewModel::stop,
            onBuild = onBuild,
            onStartOver = viewModel::startOver,
            onAppSettings = context::openAppSettings,
            onBack = onBack,
        ),
        modifier = modifier,
    )
}

@Composable
private fun RunGear(viewModel: CarWalking, gear: WalkGear) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, gear, owner) {
        launch {
            gear.camera.runUntilItFails(owner)
            viewModel.stop(WalkTrouble.CameraFailed)
        }
        gear.motion.aims.collect { viewModel.aimed(it) { into -> gear.camera.take(into.toFile()) } }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.stop() }
    DisposableEffect(viewModel) { onDispose(viewModel::stop) }
}
