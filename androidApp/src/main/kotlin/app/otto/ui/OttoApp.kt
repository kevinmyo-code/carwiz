package app.otto.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.ble.DongleCompanion
import app.otto.cartools.callAsk
import app.otto.cartools.callCar
import app.otto.cartools.guestCall
import app.otto.garage.CodesStart
import app.otto.garage.ScanState
import app.otto.garage.Taking
import app.otto.garage.hasVinOf
import app.otto.garage.lamp
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.settings.Appearance
import app.otto.settings.SavedTrialLock
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallAsk
import app.otto.voice.CallCar
import app.otto.voice.FAILURE_SHOWN_FOR
import app.otto.voice.OttoVoice
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import app.otto.voice.TOAST_SHOWN_FOR
import app.otto.voice.openIssues
import kotlin.time.Instant
import kotlinx.coroutines.flow.StateFlow

@Composable
fun OttoApp(
    viewModel: GarageViewModel,
    calls: CallViewModel,
    history: PastCallsViewModel,
    memory: MemoryViewModel,
    account: AccountViewModel,
    deleteData: DeleteDataViewModel,
    deleteUploads: DeleteUploadsViewModel,
    reportIssue: ReportIssueViewModel,
    driveHistory: DriveHistoryViewModel,
    handover: HandoverViewModel,
    car3d: Car3dTrial,
    trialLock: SavedTrialLock,
    units: Units,
    backgroundRefused: StateFlow<Boolean>,
    companion: DongleCompanion,
    appearance: Appearance,
    onChooseAppearance: (Appearance) -> Unit,
    voice: OttoVoice,
    voices: List<OttoVoice>,
    onChooseVoice: (OttoVoice) -> Unit,
    helpImprove: Boolean,
    onHelpImprove: (Boolean) -> Unit,
    recallAlerts: Boolean,
    onRecallAlerts: (Boolean) -> Unit,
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
    val garageNotSaved by viewModel.garageNotSaved.collectAsStateWithLifecycle()
    val carAdded by viewModel.carAdded.collectAsStateWithLifecycle()
    val recallTapped by viewModel.recallTapped.collectAsStateWithLifecycle()
    val logbookNotice by viewModel.logbookNotice.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val photoNotice by viewModel.photoNotice.collectAsStateWithLifecycle()
    val refused by backgroundRefused.collectAsStateWithLifecycle()
    val pastCalls by history.calls.collectAsStateWithLifecycle()
    val rateAsk by history.rateAsk.collectAsStateWithLifecycle()
    val toast by history.toast.collectAsStateWithLifecycle()
    val accountView by account.view.collectAsStateWithLifecycle()
    val synced = accountView.sync.sharesWithAccount
    val accountNotice by account.notice.collectAsStateWithLifecycle()
    val deleteDataState by deleteData.state.collectAsStateWithLifecycle()
    val deleteUploadsState by deleteUploads.state.collectAsStateWithLifecycle()
    val taking by handover.desk.taking.collectAsStateWithLifecycle()
    val issueReport by reportIssue.state.collectAsStateWithLifecycle()
    val trialOpen by trialLock.open.collectAsStateWithLifecycle()
    val shelf by memory.edits.shelf.collectAsStateWithLifecycle()
    val openIssues = remember(shelf, remembers) { if (remembers) shelf.openIssues() else emptyMap() }
    var route by rememberSaveable(stateSaver = Route.Saver) { mutableStateOf<Route>(Route.Home) }
    var codesStart by remember { mutableStateOf<CodesStart?>(null) }
    val driveRoute = route as? Route.DriveHistory
    val openCar = (route as? Route.Car)?.id ?: driveRoute?.car ?: (route as? Route.HealthHistory)?.car
    val scanActions = rememberScanActions(viewModel, target = openCar, companion)
    val use = rememberCompanionFirst(companion, viewModel::use)
    val adapterActions = remember(scanActions, use) { scanActions.copy(onPick = use) }
    var heldStart by remember { mutableStateOf<(() -> Unit)?>(null) }
    val askFirst = { start: () -> Unit -> if (aiAgreed) start() else heldStart = start }
    val callStart = rememberCallStart(calls)
    val startCallOn = { car: CallCar, ask: CallAsk? -> askFirst { callStart(car, ask) } }
    val startCall = { startCallOn(garage.callCar(), null) }
    val callLive = callScreen != null && !callScreen.call.over
    val onCallScreen = callScreen != null && callShown

    val callAboutCar = { id: CarId ->
        if (callLive) {
            calls.showLiveCall()
        } else {
            viewModel.select(id)
            startCallOn(CallCar.Garage, null)
        }
    }

    LaunchedEffect(scan) {
        val found = scan as? ScanState.Found ?: return@LaunchedEffect
        route = Route.Car(found.car)
        viewModel.dismissScan()
    }
    LaunchedEffect(carAdded) {
        carAdded?.let { route = Route.Car(it) }
    }
    LaunchedEffect(taking) {
        val added = taking as? Taking.Added ?: return@LaunchedEffect
        route = Route.Car(added.car)
        handover.desk.close()
    }
    LaunchedEffect(route) {
        if (route == Route.Settings) account.refresh()
    }
    LaunchedEffect(recallTapped, garage) {
        val tap = recallTapped ?: return@LaunchedEffect
        tap.carIn(garage)?.let { route = Route.Car(it) }
        viewModel.recallOpened(tap)
    }
    LaunchedEffect(callShown) {
        if (callShown) route = Route.Home
    }
    BackHandler(enabled = route.back != null) {
        route.back?.let { route = it }
    }

    BackHandler(enabled = taking != null && !callShown, onBack = handover.desk::close)

    val transcript = (route as? Route.Transcript)?.let { pastCalls.call(it.started) }
    LaunchedEffect(route, pastCalls) {
        if (route is Route.Transcript && pastCalls !is PastCalls.Loading && transcript == null) route = Route.PastCalls
    }
    val car = openCar?.let(garage::car)
    val page = route as? Route.CarPage
    val pageCar = page?.car?.let(garage::car)
    val liveRoute = route as? Route.LiveData
    val codesCar = (route as? Route.Codes)?.car?.let(garage::car)
    val frameRoute = route as? Route.FreezeFrame
    val frameCar = frameRoute?.car?.let(garage::car)
    val home = garage.homeCar()
    CompositionLocalProvider(LocalReducedMotion provides rememberReducedMotion()) {
        Box(modifier.fillMaxSize().background(if (onCallScreen) OttoTheme.colors.callPage else OttoTheme.colors.page).safeDrawingPadding()) {
            Column(Modifier.fillMaxSize()) {
                val screen = Modifier.fillMaxWidth().weight(1f)
                if (refused) BackgroundRefusedNotice()
                if (callScreen != null && callLive && !callShown) CallBar(callLook(callScreen), rememberCallTime(callScreen.length), onReturn = calls::showLiveCall)
                KeepsPlace(route) {
                    when {
                        callScreen != null && callShown -> CallRoute(calls, callScreen, modifier = screen, carName = home.name())
                        taking != null -> TakeCarScreen(taking, units, nameOf = { garage.car(it)?.name }, TakeActions(handover.desk::add.takeUnless { callLive }, handover.desk::openAgain, handover.desk::close), modifier = screen)
                        transcript != null -> TranscriptScreen(
                            call = transcript,
                            callLive = callLive,
                            synced = synced,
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
                            synced,
                            onOpen = { route = Route.Transcript(it.started) },
                            onDeleteAll = history::deleteAll,
                            onBack = { route = Route.Settings },
                            modifier = screen,
                        )
                        route == Route.Settings -> SettingsScreen(
                            appearance,
                            onChooseAppearance,
                            voice,
                            voices,
                            onChooseVoice,
                            helpImprove,
                            onHelpImprove,
                            recallAlerts,
                            onRecallAlerts,
                            remembers,
                            onRemembers,
                            onOpenMemory = { route = Route.Memory },
                            pastCalls,
                            onPastCalls = { route = Route.PastCalls },
                            accountView,
                            remember(account) { AccountActions(account::signIn, account::signOut, account::addToThisAccount, DeleteDataActions(account::askDelete, account::delete, account::closeDelete)) },
                            deleteDataState,
                            remember(deleteData) { DeleteDataActions(deleteData::ask, deleteData::delete, deleteData::close) },
                            deleteUploadsState,
                            remember(deleteUploads) { DeleteDataActions(deleteUploads::ask, deleteUploads::delete, deleteUploads::close) },
                            onReportIssue = reportIssue::open,
                            onNotices = { route = Route.Notices },
                            onTrialCode = trialLock::tryCode,
                            onBack = { route = Route.Home },
                            modifier = screen,
                        )
                        route == Route.Notices -> NoticesScreen(onBack = { route = Route.Settings }, modifier = screen)
                        route == Route.Memory -> MemoryRoute(memory.edits, remembers, synced, garage.cars.associate { it.id to it.name }, onBack = { route = Route.Settings }, modifier = screen)
                        route == Route.Adapter -> AdapterScreen(
                            link = link,
                            held = held,
                            scan = scan,
                            actions = adapterActions,
                            onForget = viewModel::disconnect,
                            onBack = { route = Route.Home },
                            modifier = screen,
                        )
                        liveRoute != null -> LiveDataRoute(viewModel, units, onBack = { route = liveRoute.back }, modifier = screen)
                        codesCar != null -> CodesRoute(
                            car = codesCar,
                            picked = garage.ownCar == codesCar.id,
                            open = viewModel::codesPage,
                            start = codesStart,
                            onStarted = { codesStart = null },
                            onOpenCode = { route = Route.FreezeFrame(codesCar.id, it) },
                            onShare = { route = Route.ShareScan(Route.Codes(codesCar.id)) },
                            onBack = { route = Route.Car(codesCar.id) },
                            modifier = screen,
                            scanning = { if (trialOpen) CarScan(codesCar.id, car3d.models) else DrawnScan() },
                        )
                        route is Route.AddCar -> AddCarScreen(
                            units = units,
                            onAdd = { viewModel.addByHand(it, units) },
                            vinInGarage = garage::hasVinOf,
                            onBack = { route = route.back ?: Route.Home },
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
                            synced = synced,
                            onSelect = viewModel::select,
                            onOpen = { route = Route.Car(it) },
                            onAnotherCar = {
                                viewModel.selectAnotherCar()
                                route = Route.Home
                            },
                            onDelete = viewModel::delete,
                            onAdd = { route = Route.AddCar() },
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
                            synced,
                            rememberLogbookActions(viewModel, pageCar.id),
                            rememberGiveActions(
                                handover.desk,
                                pageCar,
                                onDelete = {
                                    route = Route.Home
                                    viewModel.delete(pageCar.id)
                                }.takeUnless { callLive },
                            ),
                            onGo = { route = it },
                            modifier = screen,
                            car3d = car3d.takeIf { trialOpen },
                        )
                        car != null && driveRoute != null -> DriveHistoryRoute(
                            car = car.id,
                            open = driveHistory::open,
                            units = units,
                            onBack = { route = driveRoute.back },
                            modifier = screen,
                        )
                        car != null && route is Route.HealthHistory -> HealthHistoryRoute(
                            car = car,
                            callLive = callLive,
                            onCall = { callAboutCar(car.id) },
                            onShare = { route = Route.ShareHistory(Route.HealthHistory(car.id)) },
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
                            picked = garage.ownCar == car.id,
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
                            vinActions = vinActions(viewModel, garage, car.id),
                            sheetActions = buildSheetActions(viewModel, garage, car.id, synced),
                            onMaintenance = { route = Route.Maintenance(car.id) },
                            onCall = { callAboutCar(car.id) },
                            onAsk = { step ->
                                viewModel.select(car.id)
                                startCallOn(CallCar.Garage, step.callAsk())
                            },
                            onRepairAnswer = { tap, worked -> viewModel.answerRepair(car.id, tap, worked) },
                            onHealthHistory = { route = Route.HealthHistory(car.id) },
                            onLiveData = { route = Route.LiveData(car.id) },
                            onDriveHistory = { route = Route.DriveHistory(car.id) },
                            onGuides = { route = Route.RepairGuides(car.id) },
                            onOpenCode = { route = Route.FreezeFrame(car.id, it) },
                            onCodes = {
                                codesStart = it
                                route = Route.Codes(car.id)
                            },
                            onShareScan = { route = Route.ShareScan(Route.Car(car.id)) },
                            modifier = screen,
                            onOpen3d = if (trialOpen) ({ route = Route.Car3d(car.id) }) else null,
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
                            picks = CarPicks(onPick = viewModel::select, onAnotherCar = viewModel::selectAnotherCar, onAddCar = { route = Route.AddCar(Route.Home) }),
                            adapter = link.lamp,
                            rateAsk = rateAsk,
                            onRate = history::rate,
                            onBuildOfferClosed = viewModel::closeBuildOffer,
                            onCall = { if (callLive) calls.showLiveCall() else startCall() },
                            onGo = { route = it },
                            onShown = onHomeShown,
                            modifier = screen,
                        )
                    }
                }
            }
            accountNotice?.let { Toast(stringResource(it.toast.text), key = it, shownFor = it.toast.shownFor, onGone = { account.noticeGone(it) }, Modifier.align(Alignment.BottomCenter)) }
            toast?.let { Toast(stringResource(it.notice.text), key = it.id, shownFor = it.notice.shownFor, onGone = { history.toastGone(it) }, Modifier.align(Alignment.BottomCenter)) }
            carAdded?.let { Toast(stringResource(R.string.car_added), key = it, shownFor = TOAST_SHOWN_FOR, onGone = { viewModel.carAddedShown(it) }, Modifier.align(Alignment.BottomCenter)) }
            logbookNotice?.let { Toast(stringResource(it.change.text), key = it, shownFor = TOAST_SHOWN_FOR, onGone = { viewModel.logbookNoticeGone(it) }, Modifier.align(Alignment.BottomCenter)) }
            photoNotice?.let { Toast(stringResource(it.trouble.text), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { viewModel.photoNoticeGone(it) }, Modifier.align(Alignment.BottomCenter)) }
            garageNotSaved?.let { Toast(stringResource(R.string.garage_not_saved), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { viewModel.garageNotSavedShown(it) }, Modifier.align(Alignment.BottomCenter)) }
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
    ReportIssueSheet(
        issueReport,
        ReportIssueActions(
            onTalk = {
                reportIssue.close()
                if (callLive) calls.showLiveCall() else startCallOn(garage.callCar(), CallAsk.reportIssue())
            },
            onType = reportIssue::type,
            onEdit = reportIssue::edit,
            onSend = reportIssue::send,
            onClose = reportIssue::close,
        ),
    )
    CallBluetoothPrompt(calls, callScreen)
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

private fun PastCalls.call(started: Instant): PastCall? = (this as? PastCalls.Kept)?.calls?.firstOrNull { it.started == started }
