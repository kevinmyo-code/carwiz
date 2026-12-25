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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.ble.DongleCompanion
import app.otto.garage.CodesStart
import app.otto.garage.ScanState
import app.otto.garage.Taking
import app.otto.graph.ScreenDesk
import app.otto.model.Units
import app.otto.settings.Appearance
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallAsk
import app.otto.voice.CallCar
import app.otto.voice.OttoVoice
import app.otto.voice.PastCalls
import app.otto.voice.openIssues
import kotlinx.coroutines.flow.StateFlow

@Composable
fun OttoApp(
    viewModel: GarageViewModel,
    checked: CheckedCar,
    calls: CallViewModel,
    history: PastCallsViewModel,
    memory: MemoryViewModel,
    account: AccountViewModel,
    deleteData: DeleteDataViewModel,
    deleteUploads: DeleteUploadsViewModel,
    reportIssue: ReportIssueViewModel,
    driveHistory: DriveHistoryViewModel,
    handover: HandoverViewModel,
    checks: OwnCarCheckPages,
    screenDesk: ScreenDesk,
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
    carAlerts: Boolean,
    onCarAlerts: (Boolean) -> Unit,
    remembers: Boolean,
    onRemembers: (Boolean) -> Unit,
    aiAgreed: Boolean,
    onAgreeToAi: () -> Unit,
    onShareLog: () -> Unit,
    onHomeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val models = remember(viewModel, calls, history, memory, account, deleteData, deleteUploads, reportIssue, driveHistory, handover, checks) {
        AppModels(viewModel, calls, history, memory, account, deleteData, deleteUploads, reportIssue, driveHistory, handover, checks)
    }
    val garage = viewModel.garage.collectAsStateWithLifecycle().value ?: return
    val callScreen = calls.screen.collectAsStateWithLifecycle().value
    val callShown by calls.shown.collectAsStateWithLifecycle()
    val scan by viewModel.scan.collectAsStateWithLifecycle()
    val link by viewModel.link.collectAsStateWithLifecycle()
    val held by viewModel.held.collectAsStateWithLifecycle()
    val garageProblems by viewModel.garageProblems.collectAsStateWithLifecycle()
    val carToOpen by viewModel.carToOpen.collectAsStateWithLifecycle()
    val recallTapped by viewModel.recallTapped.collectAsStateWithLifecycle()
    val hotCar by viewModel.hotCar.collectAsStateWithLifecycle()
    val otherCar by viewModel.otherCar.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val refused by backgroundRefused.collectAsStateWithLifecycle()
    val pastCalls by history.calls.collectAsStateWithLifecycle()
    val rateAsk by history.rateAsk.collectAsStateWithLifecycle()
    val accountView by account.view.collectAsStateWithLifecycle()
    val deleteDataState by deleteData.state.collectAsStateWithLifecycle()
    val deleteUploadsState by deleteUploads.state.collectAsStateWithLifecycle()
    val taking by handover.desk.taking.collectAsStateWithLifecycle()
    val issueReport by reportIssue.state.collectAsStateWithLifecycle()
    val shelf by memory.edits.shelf.collectAsStateWithLifecycle()
    val openIssues = remember(shelf, remembers) { if (remembers) shelf.openIssues() else emptyMap() }
    var route by rememberSaveable(stateSaver = Route.Saver) { mutableStateOf<Route>(Route.Home) }
    var codesStart by remember { mutableStateOf<CodesStart?>(null) }
    val openRoute = route.shownIn(garage, pastCalls)
    val picked = garage.homeCar(checked.checker.state.collectAsStateWithLifecycle().value)
    val home = (openRoute as? Route.Car)?.let { garage.car(it.id) }?.let(HomeCar::Own) ?: picked
    val scanActions = rememberScanActions(viewModel, target = if (openRoute == Route.Home) (home as? HomeCar.Own)?.car?.id else route.scansFor, companion)
    val use = rememberCompanionFirst(companion, viewModel::use)
    val adapterActions = remember(scanActions, use) { scanActions.copy(onPick = use) }
    val heldStart by calls.heldStart.collectAsStateWithLifecycle()
    val callStart = rememberCallStart(calls)
    val startAgreed = { start: HeldStart ->
        when (start) {
            HeldStart.Chat -> calls.start(AudioMode.ChatOnly)
            is HeldStart.Spoken -> callStart(start.car, start.ask)
        }
    }
    val askFirst = { start: HeldStart -> if (aiAgreed) startAgreed(start) else calls.hold(start) }
    val startCallOn = { car: CallCar, ask: CallAsk? -> askFirst(HeldStart.Spoken(car, ask)) }
    val callLive = callScreen != null && !callScreen.call.over
    val go = { to: Route ->
        if (to is Route.Car && !callLive) {
            viewModel.select(to.id)
            route = Route.Home
        } else {
            route = to
        }
    }
    val unlessLive = { start: () -> Unit -> if (callLive) calls.showLiveCall() else start() }

    LaunchedEffect(scan) {
        val found = scan as? ScanState.Found ?: return@LaunchedEffect
        if (route.showsScan) go(Route.Car(found.car))
        viewModel.dismissScan()
    }
    LaunchedEffect(carToOpen) {
        val added = carToOpen ?: return@LaunchedEffect
        go(Route.Car(added))
        viewModel.carOpened(added)
    }
    LaunchedEffect(taking) {
        val added = taking as? Taking.Added ?: return@LaunchedEffect
        go(Route.Car(added.car))
        handover.desk.close()
    }
    LaunchedEffect(route) {
        if (route == Route.Settings) account.refresh()
    }
    LaunchedEffect(recallTapped, garage) {
        val tap = recallTapped ?: return@LaunchedEffect
        tap.carIn(garage)?.let { route = Route.Recalls(it) }
        viewModel.recallOpened(tap)
    }
    LaunchedEffect(callShown) {
        if (callShown) route = Route.Home
    }
    BackHandler(enabled = route.back != null) {
        route.back?.let(go)
    }
    BackHandler(enabled = taking != null && !callShown, onBack = handover.desk::close)
    LaunchedEffect(openRoute, pastCalls) {
        if (route is Route.Transcript && pastCalls !is PastCalls.Loading) route = openRoute
    }

    val view = AppView(
        route = if (taking == null) openRoute else Route.TakeCar(openRoute),
        garage = garage,
        home = home,
        notMine = picked as? HomeCar.Another,
        choices = AppChoices(units, appearance, voice, voices, helpImprove, recallAlerts, carAlerts, remembers),
        callLive = callLive,
        scan = scan,
        link = link,
        held = held,
        hotCar = hotCar,
        otherCar = otherCar,
        photos = photos,
        openIssues = openIssues,
        pastCalls = pastCalls,
        rateAsk = rateAsk,
        account = accountView,
        deleteData = deleteDataState,
        deleteUploads = deleteUploadsState,
        codesStart = codesStart,
        taking = taking,
    )
    val actions = AppActions(
        onGo = go,
        onCall = { unlessLive { startCallOn(checked.callCar(), null) } },
        onChat = { unlessLive { askFirst(HeldStart.Chat) } },
        onCallAbout = { car ->
            unlessLive {
                viewModel.select(car)
                startCallOn(CallCar.Garage, null)
            }
        },
        onAskAbout = { car, ask ->
            viewModel.select(car)
            startCallOn(CallCar.Garage, ask)
        },
        onCodes = { car, start ->
            codesStart = start
            route = Route.Codes(car)
        },
        onCodesStarted = { codesStart = null },
        onNotMine = {
            viewModel.selectAnotherCar()
            go(Route.Home)
        },
        onHomeShown = onHomeShown,
        onShareLog = onShareLog,
        scan = scanActions,
        adapter = adapterActions,
        check = rememberCarCheckActions(checked.checker, viewModel, companion, onGo = go),
        choose = AppChoose(onChooseAppearance, onChooseVoice, onHelpImprove, onRecallAlerts, onCarAlerts, onRemembers),
    )
    CompositionLocalProvider(LocalReducedMotion provides rememberReducedMotion()) {
        Box(modifier.fillMaxSize().background(OttoTheme.colors.page)) {
            CallStage(
                onCall = callScreen != null && callShown,
                app = { leaving ->
                    val seen = heldWhile(leaving, view)
                    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        if (refused) BackgroundRefusedNotice()
                        if (callScreen != null && seen.callLive) CallBar(callLook(callScreen), rememberCallTime(callScreen.length), onReturn = calls::showLiveCall)
                        KeepsPlace(seen.route, Modifier.fillMaxWidth().weight(1f)) { shown, turned -> AppPage(shown, heldWhile(turned, seen), actions, models) }
                    }
                },
                call = { leaving, fold ->
                    val seen = heldWhile(leaving, callScreen)
                    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        if (refused) BackgroundRefusedNotice()
                        seen?.let { CallRoute(calls, it, Modifier.fillMaxWidth().weight(1f), picked.name(), leaving, fold.reachesTheBars) }
                    }
                },
            )
            AppToasts(models, Modifier.align(Alignment.BottomCenter).safeDrawingPadding())
        }
    }
    heldStart?.let { start ->
        AiConsentSheet(
            onAgree = {
                onAgreeToAi()
                calls.dropHeldStart()
                startAgreed(start)
            },
            onNotNow = calls::dropHeldStart,
        )
    }
    ReportIssueSheet(
        issueReport,
        ReportIssueActions(
            onTalk = {
                reportIssue.close()
                if (callLive) calls.askInLiveCall(CallAsk.reportIssue()) else startCallOn(checked.callCar(), CallAsk.reportIssue())
            },
            onType = reportIssue::type,
            onEdit = reportIssue::edit,
            onSend = reportIssue::send,
            onClose = reportIssue::close,
        ),
    )
    CallBluetoothPrompt(calls, callScreen)
    val covered = taking != null || heldStart != null || issueReport != IssueReport.Closed || garageProblems.isNotEmpty() || scan is ScanState.NewCar
    VoiceScreens(screenDesk, calls, viewModel, companion, scan, covered, onGo = go)
    if (garageProblems.isNotEmpty()) GarageProblemsSheet(garageProblems, onDismiss = viewModel::dismissGarageProblems)
    (scan as? ScanState.NewCar)?.let { offer ->
        NewCarSheet(
            offer,
            onClaim = viewModel::claimScannedCar,
            onAdd = viewModel::addScannedCar,
            onJustCheck = { viewModel.notMine { looked -> startCallOn(checked.callInstead(looked), null) } }.takeUnless { callLive },
            onDismiss = viewModel::dismissScan,
        )
    }
}
