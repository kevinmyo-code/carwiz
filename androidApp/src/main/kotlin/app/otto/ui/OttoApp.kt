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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.background.notificationPermissions
import app.otto.ble.bluetoothPermissions
import app.otto.cartools.callAsk
import app.otto.cartools.callCar
import app.otto.cartools.guestCall
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.garage.lamp
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.settings.Appearance
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallAsk
import app.otto.voice.CallCar
import app.otto.voice.FAILURE_SHOWN_FOR
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import app.otto.voice.TOAST_SHOWN_FOR
import app.otto.voice.callPermissions
import app.otto.voice.micAllowed
import app.otto.voice.openIssues
import kotlin.time.Instant
import kotlinx.coroutines.flow.StateFlow

@Composable
fun OttoApp(
    viewModel: GarageViewModel,
    calls: CallViewModel,
    history: PastCallsViewModel,
    memory: MemoryViewModel,
    deleteData: DeleteDataViewModel,
    deleteUploads: DeleteUploadsViewModel,
    driveHistory: DriveHistoryViewModel,
    units: Units,
    backgroundRefused: StateFlow<Boolean>,
    appearance: Appearance,
    onChooseAppearance: (Appearance) -> Unit,
    helpImprove: Boolean,
    onHelpImprove: (Boolean) -> Unit,
    remembers: Boolean,
    onRemembers: (Boolean) -> Unit,
    aiAgreed: Boolean,
    onAgreeToAi: () -> Unit,
    onShareLog: () -> Unit,
    onHomeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val garage = viewModel.garage.collectAsStateWithLifecycle().value ?: return
    val callScreen = calls.screen.collectAsStateWithLifecycle().value
    val callShown by calls.shown.collectAsStateWithLifecycle()
    val scan by viewModel.scan.collectAsStateWithLifecycle()
    val link by viewModel.link.collectAsStateWithLifecycle()
    val held by viewModel.held.collectAsStateWithLifecycle()
    val garageProblems by viewModel.garageProblems.collectAsStateWithLifecycle()
    val memoryNotForgotten by viewModel.memoryNotForgotten.collectAsStateWithLifecycle()
    val carAdded by viewModel.carAdded.collectAsStateWithLifecycle()
    val logbookNotice by viewModel.logbookNotice.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val photoNotice by viewModel.photoNotice.collectAsStateWithLifecycle()
    val refused by backgroundRefused.collectAsStateWithLifecycle()
    val pastCalls by history.calls.collectAsStateWithLifecycle()
    val toast by history.toast.collectAsStateWithLifecycle()
    val deleteDataState by deleteData.state.collectAsStateWithLifecycle()
    val deleteUploadsState by deleteUploads.state.collectAsStateWithLifecycle()
    val shelf by memory.edits.shelf.collectAsStateWithLifecycle()
    val openIssues = remember(shelf, remembers) { if (remembers) shelf.openIssues() else emptyMap() }
    var route by rememberSaveable(stateSaver = Route.Saver) { mutableStateOf<Route>(Route.Home) }
    val openCar = (route as? Route.Car)?.id ?: (route as? Route.DriveHistory)?.car
    val scanActions = rememberScanActions(viewModel, target = openCar)
    val adapterActions = remember(scanActions, viewModel) { scanActions.copy(onPick = viewModel::use) }
    var heldStart by remember { mutableStateOf<(() -> Unit)?>(null) }
    val askFirst = { start: () -> Unit -> if (aiAgreed) start() else heldStart = start }
    val callStart = rememberCallStart(calls)
    val startCallOn = { car: CallCar, ask: CallAsk? -> askFirst { callStart(car, ask) } }
    val startCall = { startCallOn(garage.callCar(), null) }
    val callLive = callScreen != null && !callScreen.call.over
    val onCallScreen = callScreen != null && callShown

    LaunchedEffect(scan) {
        val found = scan as? ScanState.Found ?: return@LaunchedEffect
        route = Route.Car(found.car)
        viewModel.dismissScan()
    }
    LaunchedEffect(carAdded) {
        carAdded?.let { route = Route.Car(it) }
    }
    LaunchedEffect(callShown) {
        if (callShown) route = Route.Home
    }
    BackHandler(enabled = route.back != null) {
        route.back?.let { route = it }
    }

    val transcript = (route as? Route.Transcript)?.let { pastCalls.call(it.started) }
    LaunchedEffect(route, pastCalls) {
        if (route is Route.Transcript && pastCalls !is PastCalls.Loading && transcript == null) route = Route.PastCalls
    }
    val car = openCar?.let(garage::car)
    val page = route as? Route.CarPage
    val pageCar = page?.car?.let(garage::car)
    val liveCar = (route as? Route.LiveData)?.car
    val frameRoute = route as? Route.FreezeFrame
    val frameCar = frameRoute?.car?.let(garage::car)
    val home = garage.homeCar()
    val dark = appearance.isDark(isSystemInDarkTheme())
    CompositionLocalProvider(LocalReducedMotion provides rememberReducedMotion()) {
        Box(modifier.fillMaxSize().background(if (onCallScreen) OttoTheme.colors.callPage else OttoTheme.colors.page).safeDrawingPadding()) {
            Column(Modifier.fillMaxSize()) {
                val screen = Modifier.fillMaxWidth().weight(1f)
                if (refused) BackgroundRefusedNotice()
                if (callScreen != null && callLive && !callShown) CallBar(callLook(callScreen), rememberCallTime(callScreen.length), onReturn = calls::showLiveCall)
                when {
                    callScreen != null && callShown -> CallRoute(calls, callScreen, modifier = screen, carName = home.name())
                    transcript != null -> TranscriptScreen(
                        call = transcript,
                        callLive = callLive,
                        onCall = { if (callLive) calls.showLiveCall() else startCall() },
                        onDelete = {
                            history.delete(transcript)
                            route = Route.PastCalls
                        },
                        onBack = { route = Route.PastCalls },
                        modifier = screen,
                    )
                    route == Route.PastCalls || route is Route.Transcript -> PastCallsScreen(
                        pastCalls,
                        onOpen = { route = Route.Transcript(it.started) },
                        onDeleteAll = history::deleteAll,
                        onBack = { route = Route.Settings },
                        modifier = screen,
                    )
                    route == Route.Settings -> SettingsScreen(
                        appearance,
                        onChooseAppearance,
                        helpImprove,
                        onHelpImprove,
                        remembers,
                        onRemembers,
                        onOpenMemory = { route = Route.Memory },
                        pastCalls,
                        onPastCalls = { route = Route.PastCalls },
                        deleteDataState,
                        remember(deleteData) { DeleteDataActions(deleteData::ask, deleteData::delete, deleteData::close) },
                        deleteUploadsState,
                        remember(deleteUploads) { DeleteDataActions(deleteUploads::ask, deleteUploads::delete, deleteUploads::close) },
                        onNotices = { route = Route.Notices },
                        onBack = { route = Route.Home },
                        modifier = screen,
                    )
                    route == Route.Notices -> NoticesScreen(onBack = { route = Route.Settings }, modifier = screen)
                    route == Route.Memory -> MemoryRoute(memory.edits, remembers, garage.cars.associate { it.id to it.name }, onBack = { route = Route.Settings }, modifier = screen)
                    route == Route.Adapter -> AdapterScreen(
                        link = link,
                        held = held,
                        scan = scan,
                        actions = adapterActions,
                        onForget = viewModel::disconnect,
                        onBack = { route = Route.Home },
                        modifier = screen,
                    )
                    liveCar != null -> LiveDataRoute(viewModel, units, onBack = { route = Route.Car(liveCar) }, modifier = screen)
                    route == Route.AddCar -> AddCarScreen(
                        units = units,
                        onAdd = { viewModel.addByHand(it, units) },
                        onBack = { route = Route.Garage },
                        modifier = screen,
                    )
                    route == Route.Garage -> GarageScreen(
                        garage = garage,
                        photos = photos,
                        link = link,
                        held = held,
                        scan = scan,
                        scanActions = scanActions,
                        callLive = callLive,
                        onSelect = viewModel::select,
                        onOpen = { route = Route.Car(it) },
                        onAnotherCar = {
                            viewModel.selectAnotherCar()
                            route = Route.Home
                        },
                        onDelete = viewModel::delete,
                        onAdd = { route = Route.AddCar },
                        onShareLog = onShareLog,
                        onDisconnect = viewModel::disconnect,
                        onOpenAdapter = { route = Route.Adapter },
                        onBack = { route = Route.Home },
                        modifier = screen,
                        notificationsOff = rememberNotificationsOff(),
                    )
                    page != null && pageCar != null -> CarPageRoute(
                        page,
                        pageCar,
                        units,
                        rememberLogbookActions(viewModel, pageCar.id),
                        onGo = { route = it },
                        modifier = screen,
                    )
                    car != null && route is Route.DriveHistory -> DriveHistoryRoute(
                        page = remember(car.id) { driveHistory.open(car.id) },
                        units = units,
                        onBack = { route = Route.Car(car.id) },
                        modifier = screen,
                    )
                    frameRoute != null && frameCar != null -> FreezeFrameRoute(
                        car = frameCar,
                        code = frameRoute.code,
                        units = units,
                        trendOf = { driveHistory.trend(frameCar, frameRoute.code, it) },
                        onBack = { route = Route.Car(frameCar.id) },
                        modifier = screen,
                    )
                    car != null -> CarDashboard(
                        car = car,
                        openIssues = openIssues[car.id].orEmpty(),
                        photo = photos[car.id],
                        photoActions = rememberCarPhotoActions(viewModel, car.id),
                        units = units,
                        scan = scan,
                        scanActions = scanActions,
                        callLive = callLive,
                        onBack = { route = Route.Home },
                        onSwitch = { route = Route.Garage },
                        onRename = { viewModel.rename(car.id, it) },
                        onMaintenance = { route = Route.Maintenance(car.id) },
                        onCall = {
                            if (callLive) {
                                calls.showLiveCall()
                            } else {
                                viewModel.select(car.id)
                                startCallOn(CallCar.Garage, null)
                            }
                        },
                        onAsk = { step ->
                            viewModel.select(car.id)
                            startCallOn(CallCar.Garage, step.callAsk())
                        },
                        onLiveData = { route = Route.LiveData(car.id) },
                        onDriveHistory = { route = Route.DriveHistory(car.id) },
                        onGuides = { route = Route.RepairGuides(car.id) },
                        onOpenCode = { route = Route.FreezeFrame(car.id, it) },
                        modifier = screen,
                    )
                    garage.cars.isEmpty() && home != HomeCar.Another -> FirstRunScreen(
                        onCall = { if (callLive) calls.showLiveCall() else startCall() },
                        onChat = { if (callLive) calls.showLiveCall() else askFirst { calls.start(AudioMode.ChatOnly) } },
                        onGarage = { route = Route.Garage },
                        onSettings = { route = Route.Settings },
                        modifier = screen,
                    )
                    else -> HomeScreen(
                        cars = garage.cars,
                        car = home,
                        units = units,
                        callLive = callLive,
                        look = HomeLook(dark) { onChooseAppearance(if (dark) Appearance.Light else Appearance.Dark) },
                        picks = CarPicks(onPick = viewModel::select, onAnotherCar = viewModel::selectAnotherCar, onGarage = { route = Route.Garage }),
                        adapter = link.lamp,
                        onAdapter = { route = Route.Adapter },
                        onCall = { if (callLive) calls.showLiveCall() else startCall() },
                        onSettings = { route = Route.Settings },
                        onOpenCar = { route = Route.Car(it) },
                        onShown = onHomeShown,
                        modifier = screen,
                    )
                }
            }
            toast?.let { Toast(stringResource(it.notice.text), key = it.id, shownFor = it.notice.shownFor, onGone = { history.toastGone(it) }, Modifier.align(Alignment.BottomCenter)) }
            carAdded?.let { Toast(stringResource(R.string.car_added), key = it, shownFor = TOAST_SHOWN_FOR, onGone = { viewModel.carAddedShown(it) }, Modifier.align(Alignment.BottomCenter)) }
            logbookNotice?.let { Toast(stringResource(it.change.text), key = it, shownFor = TOAST_SHOWN_FOR, onGone = { viewModel.logbookNoticeGone(it) }, Modifier.align(Alignment.BottomCenter)) }
            photoNotice?.let { Toast(stringResource(it.trouble.text), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { viewModel.photoNoticeGone(it) }, Modifier.align(Alignment.BottomCenter)) }
            memoryNotForgotten?.let { Toast(stringResource(R.string.car_notes_not_cleared), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { viewModel.memoryNoticeGone(it) }, Modifier.align(Alignment.BottomCenter)) }
        }
    }
    heldStart?.let { start ->
        AiConsentSheet(
            onAgree = {
                onAgreeToAi()
                heldStart = null
                start()
            },
            onNotNow = { heldStart = null },
        )
    }
    if (garageProblems.isNotEmpty()) GarageProblemsSheet(garageProblems, onDismiss = viewModel::dismissGarageProblems)
    (scan as? ScanState.NewCar)?.let { offer ->
        NewCarSheet(
            offer.vin,
            offer.couldBe,
            onClaim = viewModel::claimScannedCar,
            onAdd = viewModel::addScannedCar,
            onJustCheck = { viewModel.notMine { looked -> startCallOn(guestCall(looked, units), null) } }.takeUnless { callLive },
            onDismiss = viewModel::dismissScan,
        )
    }
}

@Composable
private fun rememberCallStart(calls: CallViewModel): (CallCar, CallAsk?) -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        calls.startAskedCall(if (context.micAllowed()) AudioMode.Speaker else AudioMode.ChatOnly)
    }
    return remember(calls, ask) {
        { car, callAsk ->
            val missing = context.missing(callPermissions())
            calls.askedToCall(car, callAsk)
            if (missing.isEmpty()) calls.start(AudioMode.Speaker, car, callAsk) else ask.launch(missing.toTypedArray())
        }
    }
}

@Composable
private fun rememberCarPhotoActions(viewModel: GarageViewModel, car: CarId): CarPhotoActions = remember(viewModel, car) {
    CarPhotoActions(
        onChosen = { viewModel.savePhoto(car, it) },
        onRemove = { viewModel.removePhoto(car) },
        onNoPhotoApp = { viewModel.photoFailed(CarPhotoTrouble.NoPhotoApp) },
    )
}

@Composable
private fun rememberLogbookActions(viewModel: GarageViewModel, car: CarId): LogbookActions = remember(viewModel, car) {
    LogbookActions(
        onLog = { viewModel.logService(car, it.entry, it.fix) },
        onEdit = { at, entry -> viewModel.editService(car, at, entry) },
        onDelete = { viewModel.deleteService(car, it) },
        onIntervals = { viewModel.setIntervals(car, it) },
        onOdometer = { viewModel.saveOdometer(car, it) },
    )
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

private fun PastCalls.call(started: Instant): PastCall? = (this as? PastCalls.Kept)?.calls?.firstOrNull { it.started == started }

private fun Context.missing(permissions: List<String>): List<String> =
    permissions.filterNot { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
