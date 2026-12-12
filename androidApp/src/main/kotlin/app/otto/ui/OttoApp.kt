package app.otto.ui

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.background.notificationPermissions
import app.otto.ble.bluetoothPermissions
import app.otto.garage.CarId
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.settings.Appearance
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.micAllowed
import kotlinx.coroutines.flow.StateFlow

@Composable
fun OttoApp(
    viewModel: GarageViewModel,
    calls: CallViewModel,
    backgroundRefused: StateFlow<Boolean>,
    appearance: Appearance,
    onChooseAppearance: (Appearance) -> Unit,
    onShareLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val garage = viewModel.garage.collectAsStateWithLifecycle().value ?: return
    val call by calls.screen.collectAsStateWithLifecycle()
    val callShown by calls.shown.collectAsStateWithLifecycle()
    val scan by viewModel.scan.collectAsStateWithLifecycle()
    val link by viewModel.link.collectAsStateWithLifecycle()
    val garageProblems by viewModel.garageProblems.collectAsStateWithLifecycle()
    val refused by backgroundRefused.collectAsStateWithLifecycle()
    var openCar by rememberSaveable { mutableStateOf<String?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val scanActions = rememberScanActions(viewModel, target = openCar?.let(::CarId))
    val startCall = rememberCallStart(calls)

    LaunchedEffect(scan) {
        val found = scan as? ScanState.Found ?: return@LaunchedEffect
        openCar = found.car.value
        viewModel.dismissScan()
    }
    BackHandler(enabled = settingsOpen || adding || openCar != null) {
        when {
            settingsOpen -> settingsOpen = false
            adding -> adding = false
            else -> openCar = null
        }
    }

    val car = openCar?.let { garage.car(CarId(it)) }
    val inCall = call
    Column(modifier.fillMaxSize().background(OttoTheme.colors.page).safeDrawingPadding()) {
        val screen = Modifier.fillMaxWidth().weight(1f)
        if (refused) BackgroundRefusedNotice()
        if (inCall != null && !callShown && !inCall.call.over) CallBar(onReturn = calls::showLiveCall)
        when {
            inCall != null && callShown -> CallRoute(calls, inCall, modifier = screen)
            settingsOpen -> SettingsScreen(appearance, onChooseAppearance, onBack = { settingsOpen = false }, modifier = screen)
            adding -> AddCarScreen(
                onSave = { name, vin ->
                    viewModel.addCar(name, vin)
                    adding = false
                },
                onBack = { adding = false },
                modifier = screen,
            )
            car != null -> CarDashboard(
                car = car,
                scan = scan,
                scanActions = scanActions,
                onBack = { openCar = null },
                onRename = { viewModel.rename(car.id, it) },
                onCall = {
                    viewModel.select(car.id)
                    startCall()
                },
                modifier = screen,
            )
            else -> GarageScreen(
                garage = garage,
                link = link,
                scan = scan,
                scanActions = scanActions,
                onOpen = {
                    viewModel.select(it)
                    openCar = it.value
                },
                onDelete = viewModel::delete,
                onAdd = { adding = true },
                onShareLog = onShareLog,
                onDisconnect = viewModel::disconnect,
                onSettings = { settingsOpen = true },
                modifier = screen,
                notificationsOff = rememberNotificationsOff(),
            )
        }
    }
    if (garageProblems.isNotEmpty()) GarageProblemsDialog(garageProblems, onDismiss = viewModel::dismissGarageProblems)
    (scan as? ScanState.NewCar)?.let { offer ->
        NewCarDialog(offer.vin, onAdd = viewModel::addScannedCar, onDismiss = viewModel::dismissScan)
    }
}

@Composable
private fun rememberCallStart(calls: CallViewModel): () -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        calls.start(if (context.micAllowed()) AudioMode.Speaker else AudioMode.ChatOnly)
    }
    return remember(calls, ask) {
        {
            val missing = context.missing(listOf(MIC_PERMISSION) + notificationPermissions())
            if (missing.isEmpty()) calls.start(AudioMode.Speaker) else ask.launch(missing.toTypedArray())
        }
    }
}

@Composable
private fun rememberScanActions(viewModel: GarageViewModel, target: CarId?): ScanActions {
    val context = LocalContext.current
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.search(target)
    }
    val turnOnBluetooth = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.search(target)
    }
    return remember(viewModel, target, askPermission, turnOnBluetooth) {
        val start = {
            val missing = context.missing(bluetoothPermissions() + notificationPermissions())
            if (missing.isEmpty()) viewModel.search(target) else askPermission.launch(missing.toTypedArray())
        }
        ScanActions(
            onStart = start,
            onPick = viewModel::pick,
            onFix = { problem ->
                when (problem) {
                    ScanProblem.NotAllowed -> askPermission.launch(bluetoothPermissions().toTypedArray())
                    ScanProblem.BluetoothOff -> turnOnBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                    ScanProblem.LocationOff -> context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    else -> start()
                }
            },
            onOpenAppSettings = context::openAppSettings,
            onDismiss = viewModel::dismissScan,
        )
    }
}

private fun Context.missing(permissions: List<String>): List<String> =
    permissions.filterNot { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
