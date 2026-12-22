package app.otto.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.walk.WalkGear
import kotlinx.coroutines.launch

@Composable
fun CarWalkRoute(car: SavedCar, viewModel: CarWalkViewModel, gear: WalkGear, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val phase by viewModel.phase.collectAsStateWithLifecycle()
    val walk by viewModel.walk.collectAsStateWithLifecycle()
    val bearing = viewModel.bearing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val zipName = asFileName(stringResource(R.string.walk_zip_name, car.name))
    val scope = rememberCoroutineScope()
    var sending by remember { mutableStateOf(false) }
    val askForCamera = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        if (granted) viewModel.start() else viewModel.rest(WalkTrouble.CameraRefused)
    }
    LaunchedEffect(viewModel, car.id) { viewModel.open(car.id) }
    if (phase is WalkPhase.CameraOn) RunGear(viewModel, gear)
    CarWalkScreen(
        car.name,
        phase,
        walk,
        bearing = { bearing.value },
        sending = sending,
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
            onSend = {
                scope.launch {
                    sending = true
                    try {
                        viewModel.zip(zipName)?.let { shareWalk(context, it, car.name) }
                    } finally {
                        sending = false
                    }
                }
            },
            onStartOver = viewModel::startOver,
            onAppSettings = context::openAppSettings,
            onBack = onBack,
        ),
        modifier = modifier,
    )
}

@Composable
private fun RunGear(viewModel: CarWalkViewModel, gear: WalkGear) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, gear, owner) {
        launch {
            gear.camera.runUntilItFails(owner)
            viewModel.stop(WalkTrouble.CameraFailed)
        }
        gear.motion.aims.collect { viewModel.aimed(it, gear.camera::take) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.stop() }
    DisposableEffect(viewModel) { onDispose(viewModel::stop) }
}
