package app.otto.ios

import app.otto.backend.AccountLink
import app.otto.backend.AppAttestProver
import app.otto.backend.BackendAccountServer
import app.otto.backend.BackendCarTransfers
import app.otto.backend.BackendInstallRemoval
import app.otto.backend.BackendLogUploads
import app.otto.backend.BackendOutcomeUploads
import app.otto.backend.BackendPushRegistrations
import app.otto.backend.BackendRefused
import app.otto.backend.BackendRegistration
import app.otto.backend.BackendReportSealer
import app.otto.backend.BackendSyncServer
import app.otto.backend.BackendTranscriptUploads
import app.otto.backend.BackendVehicleKnowledge
import app.otto.backend.BackendWantedBuilds
import app.otto.backend.BearerCalls
import app.otto.backend.InstallDevice
import app.otto.backend.InstallRemoval
import app.otto.backend.InstallToken
import app.otto.backend.NoBackendKnowledge
import app.otto.backend.NoCarTransferServer
import app.otto.backend.NoLogServer
import app.otto.backend.NoOutcomeServer
import app.otto.backend.NoPushServer
import app.otto.backend.NoReportSealer
import app.otto.backend.NoTranscriptServer
import app.otto.backend.NoWantedBuilds
import app.otto.backend.Platform
import app.otto.backend.TokenStore
import app.otto.cartesia.SonicSpeaker
import app.otto.cartools.GarageNameBook
import app.otto.garage.CarHandovers
import app.otto.garage.CarLeftover
import app.otto.garage.DRIVE_FOLDER
import app.otto.garage.PendingLog
import app.otto.garage.RollingLog
import app.otto.graph.AppUpdates
import app.otto.graph.AppBuild
import app.otto.graph.BackendPorts
import app.otto.graph.CallParts
import app.otto.graph.DirectVoice
import app.otto.graph.GraphScopes
import app.otto.graph.MemoryFiles
import app.otto.graph.OttoGraph
import app.otto.graph.PhoneFiles
import app.otto.graph.RecallTap
import app.otto.graph.SyncPorts
import app.otto.graph.UpdatePorts
import app.otto.graph.UserSwitches
import app.otto.graph.VendorLinks
import app.otto.model.Units
import app.otto.obd.LogTopic
import app.otto.voice.AudioMode
import app.otto.voice.CallAsk
import app.otto.voice.CallAudio
import app.otto.voice.CallCar
import app.otto.voice.CallLog
import app.otto.voice.ClipsAhead
import app.otto.voice.DeleteOutcome
import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import app.otto.voice.FixedClips
import app.otto.voice.HomeWarmUp
import app.otto.voice.OttoCall
import app.otto.voice.OttoVoice
import app.otto.voice.PastCallEdits
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.Preconnect
import app.otto.voice.SpeechPreconnect
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceSetting
import app.otto.voice.VoiceVendors
import app.otto.voice.demo.DemoLanguageModel
import app.otto.voice.demo.DemoSpeechToText
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoFeedbackBox
import app.otto.voice.demo.SilentTextToSpeech
import app.otto.voice.openIssues
import app.otto.voice.turn.SileroVoiceActivity
import app.otto.voice.turn.SmartTurnEnd
import app.otto.voice.turn.TurnModels
import app.otto.voice.turn.TurnOneListener
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSLocale
import platform.Foundation.autoupdatingCurrentLocale
import platform.Foundation.countryCode

class OttoPhone(backendUrl: String, tokens: TokenStore, onnx: OnnxModels, notifications: NotificationPrompt, alerts: DriveAlertPoster, signIn: ProviderSignIn, cipher: PhoneCipher) {
    private val pendingLog = PendingLog()
    private val garageLog = IphoneDebugLog(RollingLog(PhoneLogParts(PhoneFolder.unbackedUp(LOGS))), uploads = pendingLog)
    private val log = VoiceLog { garageLog.write(LogTopic.Voice, it) }
    private val http = FoundationHttp()
    private val backendCalls = FoundationCalls(http)
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val calls = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val install = backendUrl.takeIf { it.isNotBlank() }?.let { InstallToken(tokens, calls, BackendRegistration(backendCalls, it, InstallDevice.Phone)) }
    private val knowledge: VehicleKnowledge = install?.let { BackendVehicleKnowledge(BearerCalls(backendCalls, it), backendUrl) } ?: NoBackendKnowledge
    private val direct = install?.let {
        val links = VendorLinks(FoundationModelLink(http)) { what, log -> FoundationCartesiaSockets(http, what, log) }
        DirectVoice(BearerCalls(backendCalls, it), backendUrl, links, AppBuild(AppBundle.version, Platform.Iphone), calls, AppAttestProver(DeviceCheckKeys()), log)
    }
    private val turnModels by lazy { TurnModels(NativeTurnModels(onnx), calls) }
    private val consent = DefaultsAiConsent()
    private val homeWarmUp = HomeWarmUp(homePreconnect(), calls, TimeSource.Monotonic, log)
    private val screen = MainScope()
    private val voiceSetting = VoiceSetting(DefaultsPickedVoice(), setOf(region()), SonicSpeaker.ready)
    private val clips = ClipsAhead(background, log, voiceSetting.voice, Random.Default) { voice -> BundleClipFiles().let { FixedClips.load(voice, it, AvAudioClipDecoder(it), log) } }
    private val remembering = DefaultsRemembers()
    private val helping = DefaultsHelpImprove()
    private val recallAlerting = DefaultsRecallAlerts()
    private val carAlerting = DefaultsCarAlerts()

    val voiceSettings = PhoneSettingsHand()

    private val shown = MutableStateFlow(false)
    private val radio = CoreBluetoothRadio(garageLog)
    private val garageFolder = PhoneFolder.backedUp(GARAGE)
    private val garageCopy = FoundationUnreadableCopy(garageFolder, UNREADABLE)
    private val carPhotos = CarPhotos(garageFolder)
    private val car3dParts = Phone3dParts(backendCalls, install, backendUrl, screen, garageLog)
    private val graph = OttoGraph(
        GraphScopes(screen = screen, calls = calls, work = background),
        phoneFiles(),
        radio,
        IphoneSetup(radio) { updates.waiting },
        AppBundle.version,
        FoundationVinDecoder(http),
        BackendPorts(
            reachable = install != null,
            transcripts = install?.let { BackendTranscriptUploads(backendCalls, it, backendUrl, AppBundle.version, Platform.Iphone) } ?: NoTranscriptServer,
            outcomes = install?.let { BackendOutcomeUploads(backendCalls, it, backendUrl, AppBundle.version, Platform.Iphone) } ?: NoOutcomeServer,
            logs = install?.let { BackendLogUploads(backendCalls, it, backendUrl, AppBundle.version, Platform.Iphone) } ?: NoLogServer,
            feedback = direct?.feedback ?: NoFeedbackBox,
            push = install?.let { BackendPushRegistrations(backendCalls, it, backendUrl, AppBundle.version, Platform.Iphone) } ?: NoPushServer,
            knowledge = knowledge,
        ),
        UserSwitches(remembering.on, helping.on, recallAlerting.on, carAlerting.on, voiceSetting, voiceSettings::choose),
        linkOpen = flowOf(true),
        appShown = shown,
        { Units.ofRegion(region()) },
        ::newCall,
        forgetLeftoverShot = {},
        carFiles = car3dParts.leftovers + mapOf(
            CarLeftover.Photo to { car -> withContext(Dispatchers.IO) { carPhotos.remove(car) } },
            CarLeftover.Reports to { withContext(Dispatchers.IO) { sharedFiles.erasePdfs() } },
        ),
        garageLog,
        pendingLog,
        log,
        suspendsOffScreen = true,
    )
    private val updates: AppUpdates = graph.appUpdates(
        AppBundle.build,
        UpdatePorts(
            wanted = if (install != null) BackendWantedBuilds(backendCalls, backendUrl, Platform.Iphone) else NoWantedBuilds,
            store = { it.storeUrl != null },
            declined = DefaultsDeclinedBuild(),
        ),
    )
    private val current = graph.currentCall
    private val pastCalls = PastCallEdits(graph.callHistory, graph.pastCallDeletion, screen)
    private val openIssues = combine(graph.callMemory.shelf, remembering.on) { shelf, on -> if (on) shelf.openIssues() else emptyMap() }

    val voiceScreens = PhoneScreensDesk(graph.screenDesk)

    val sharedFiles = SharedFiles()

    val reports = PhoneReports(install?.let { BackendReportSealer(BearerCalls(backendCalls, it), backendUrl) } ?: NoReportSealer, screen, garageLog)

    val handover = PhoneHandover(
        CarHandovers(graph.garage, install?.let { BackendCarTransfers(BearerCalls(backendCalls, it), backendUrl, garageLog) } ?: NoCarTransferServer, NativeSyncCipher(cipher), Clock.System, garageLog),
        graph.garage,
        graph.units,
        screen,
    )

    val garage = PhoneGarage(graph, screen, radio, notifications, shown, carPhotos, openIssues)

    val carChecks = PhoneOwnCarChecks(graph.garage, graph.carChecks, ::screenChild)

    val car3d = PhoneCar3d(car3dParts, graph.garage, graph.units, screen)

    val carWalk = PhoneCarWalk(car3dParts, screen)

    val carCheck = PhoneCarCheck(graph, screen, radio, notifications)

    private val synced = install?.let {
        val link = AccountLink(BackendAccountServer(BearerCalls(backendCalls, it), backendUrl), ProviderSignInTokens(signIn), DefaultsAccountStore(), GarageNameBook(graph.garage), it, log)
        SyncedAccount(link, graph.phoneSync(AppBundle.build, link, SyncPorts(BackendSyncServer(backendCalls, it, backendUrl), NativeSyncCipher(cipher))))
    }

    val account = PhoneAccount(synced, screen)

    private val callBluetooth = CallBluetooth(radio, notifications, graph.bluetoothRequest, graph.setupRetry, current, shown, log)

    private val dataDeletion = graph.dataDeletion(
        install ?: InstallToken(tokens, calls) { throw noBackend() },
        if (install != null) BackendInstallRemoval(backendCalls, backendUrl) else InstallRemoval { throw noBackend() },
        synced?.sync,
        iphoneFiles(garageCopy, sharedFiles, carPhotos, car3dParts, garageLog),
        Dispatchers.IO,
    )

    private val driveAlerts = graph.driveAlerts { alert, make, silent ->
        alerts.post(DriveAlertNotice(alert, driveAlertView(alert, make, graph.units()), silent, garageLog))
    }

    private var starting: Job? = null

    val demoVoice: Boolean = install == null

    val remembers: Boolean get() = remembering.on.value

    val helpsImprove: Boolean get() = helping.on.value

    val recallAlerts: Boolean get() = recallAlerting.on.value

    val voice: OttoVoice get() = voiceSetting.voice.value

    val offeredVoices: List<OttoVoice> get() = voiceSetting.offered

    val carAlerts: Boolean get() = carAlerting.on.value

    val agreedToAi: Boolean get() = consent.agreed

    init {
        catchCrashes { crash ->
            garageLog.crashed(crash)
            graph.logUploader.crashed(crash)
        }
        garageLog.settleWhenTheAppLeaves()
        graph.start()
        synced?.let { background.launch { it.sync.run() } }
        BackgroundLink(radio, graph.carWatch, garageLog).start(screen)
        screen.launch { driveAlerts.run() }
        screen.launch { callBluetooth.run() }
        clips.decodeAhead()
        screen.launch { updates.run() }
        screen.launch { keepScreenOn(current.call, car3dParts.walking.phase) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun watch(onChange: (CallView?) -> Unit): CallWatch = CallWatch(
        screen.launch {
            current.call
                .flatMapLatest { call -> call?.views(graph.bluetoothRequest.ask) ?: flowOf(null) }
                .collect { onChange(it) }
        },
    )

    fun start(mode: AudioMode) = startOn(mode, graph.callCar())

    fun startAsking(mode: AudioMode, ask: CallAsk) = startOn(mode, graph.callCar(), ask)

    fun checkOnly(mode: AudioMode) = garage.notMine { startOn(mode, graph.checkInstead(it)) }

    fun hangUp() {
        starting?.cancel()
        current.close()
    }

    fun type(text: String) {
        current.call.value?.type(text)
    }

    fun show(jpeg: NSData): PhotoOutcome {
        val photo = try {
            Photo(jpeg.toByteArray(), PhotoType.Jpeg)
        } catch (e: IllegalArgumentException) {
            log.write("photo not sent: $e")
            return PhotoOutcome.Unreadable
        }
        val call = current.call.value?.takeUnless { it.state.value.over }
        if (call == null) {
            log.write("photo not sent: the call is over")
            return PhotoOutcome.CallOver
        }
        log.write("photo sent: $photo")
        call.show(photo)
        return PhotoOutcome.Sent
    }

    fun switchTo(mode: AudioMode) {
        current.call.value?.switchTo(mode)
    }

    fun mute(on: Boolean) {
        current.call.value?.mute(on)
    }

    fun remember(on: Boolean) = remembering.choose(on)

    fun helpImprove(on: Boolean) = helping.choose(on)

    fun recallAlert(on: Boolean) = recallAlerting.choose(on)

    fun chooseVoice(voice: OttoVoice) = voiceSetting.choose(voice)

    fun carAlert(on: Boolean) = carAlerting.choose(on)

    fun pushToken(token: String) {
        graph.pushToken.value = token
    }

    fun recallCar(data: Map<Any?, *>): String? {
        val tap = RecallTap.of(data.entries.associate { (key, value) -> key.toString() to value?.toString() }) ?: return null
        return graph.garage.garage.value?.let(tap::carIn)?.value
    }

    fun agreeToAi() = consent.agree()

    fun deleteUploads(onDone: (DeleteOutcome) -> Unit) {
        screen.launch { onDone(graph.transcriptUploader.deleteUploaded()) }
    }

    fun askWhetherAccountKeepsCopy(onAnswer: (Boolean) -> Unit) {
        screen.launch { onAnswer(dataDeletion.accountKeepsCopy()) }
    }

    fun deleteMyData(onDone: (outcome: DataDeletionOutcome, accountKeepsCopy: Boolean) -> Unit) {
        screen.launch { dataDeletion.delete().let { onDone(outcomeOf(it), dataDeletion.accountKeepsCopyAfter(it)) } }
    }

    fun shareDebugLog(onFile: (String?) -> Unit) {
        screen.launch { onFile(sharedDebugLog()) }
    }

    fun sendReport(report: Feedback, onDone: (sent: Boolean) -> Unit) {
        screen.launch { onDone(graph.reports.send(report) == FeedbackSent.Sent) }
    }

    fun homeShown() = homeWarmUp.homeShown()

    fun watchUpdates(onChange: (UpdateAsk?) -> Unit): CallWatch = CallWatch(
        screen.launch { updates.prompt.collect { prompt -> onChange(prompt?.let(::updateAsk)) } },
    )

    fun updateNotNow() = updates.notNow()

    fun openMemory(onChange: (MemoryPageView) -> Unit): OpenMemory = OpenMemory(graph.callMemory, remembering.on, garage, screenChild(), onChange)

    fun openPastCalls(onChange: (PastCallsPageView) -> Unit): OpenPastCalls = OpenPastCalls(pastCalls, screenChild(), onChange)

    fun openDriveHistory(car: GarageCarView, onChange: (DriveHistoryPageView) -> Unit): OpenDriveHistory = garage.openDriveHistory(car, screenChild(), onChange)

    fun openCodes(car: GarageCarView, onChange: (CodesStepView) -> Unit): OpenCodes = garage.openCodes(car, screenChild(), onChange)

    fun frameTrend(car: GarageCarView, code: String, onLoaded: (FrameTrendView) -> Unit): CallWatch = garage.frameTrend(car, code, screen, onLoaded)

    private fun startOn(mode: AudioMode, car: CallCar, ask: CallAsk? = null) {
        if (current.onACall || starting?.isActive == true) return
        starting = screen.launch {
            install?.let { registered(it) }
            clips.ready()
            current.start(mode, car, ask)
        }
    }

    private suspend fun sharedDebugLog(): String? = try {
        sharedFiles.debugLog(garageLog)
    } catch (e: IllegalStateException) {
        garageLog.write(LogTopic.Garage, "debug log not shared: ${e.message}")
        null
    }

    private fun screenChild(): CoroutineScope = CoroutineScope(screen.coroutineContext + SupervisorJob(screen.coroutineContext[Job]))

    private suspend fun registered(install: InstallToken) {
        try {
            install.value()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write("install registration failed: ${e.message}")
        }
    }

    private fun newCall(mode: AudioMode, car: CallCar, parts: CallParts): OttoCall {
        val callLog = CallLog(log)
        val vendors = vendors(callLog)
        setCategoryBeforeCall(mode, callLog)
        val audioGraph = CallAudioGraph(callLog)
        val routing = AvAudioRouting(audioGraph, callLog)
        val decoded = clips.decoded()
        val audio = CallAudio(AvAudioMicrophone(audioGraph, callLog), AvAudioSpeaker(audioGraph, decoded.sounds), routing, routing.holds, routing.bluetooth)
        return parts.call(mode, audio, vendors, decoded.picker, knowledge, callLog, car)
    }

    private fun phoneFiles(): PhoneFiles {
        val pastCalls = PhoneFolder.unbackedUp(PAST_CALLS)
        val memory = direct?.distiller(log)?.let { distiller ->
            val folder = PhoneFolder.unbackedUp(MEMORY)
            MemoryFiles(FoundationTextFile(folder, "memory.json"), FoundationUnreadableCopy(folder, UNREADABLE), distiller)
        }
        return PhoneFiles(
            FoundationTextFile(garageFolder, "garage.json"),
            garageCopy,
            FoundationTextFile(garageFolder, "held-adapter.json"),
            PhoneDriveFolder(PhoneFolder.unbackedUp(DRIVE_FOLDER)),
            FoundationTextFile(pastCalls, "calls.json"),
            FoundationUnreadableCopy(pastCalls, UNREADABLE),
            memory,
            FoundationTextFile(PhoneFolder.unbackedUp(LOGS), "crash.json"),
        )
    }

    private fun vendors(callLog: VoiceLog): VoiceVendors {
        if (direct == null) {
            callLog.write("DEMO VOICE: this build has no OTTO_BACKEND_URL, so Otto hears and speaks through the demo vendors")
            return VoiceVendors(DemoSpeechToText(), DemoLanguageModel(), SilentTextToSpeech(), SileroVoiceActivity(turnModels.silero), SmartTurnEnd(turnModels.smartTurn), NoConsultant, NoFeedbackBox, turnListener = TurnOneListener(turnModels.turnOne))
        }
        callLog.write("voice route=backend")
        return direct.vendors(turnModels, voiceSetting.voice::value, callLog)
    }

    private fun homePreconnect(): SpeechPreconnect = direct?.preconnect { consent.agreed } ?: SpeechPreconnect { Preconnect.Skipped(DEMO_VOICE) }

    private fun noBackend() = BackendRefused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")

    private fun region(): String = NSLocale.autoupdatingCurrentLocale.countryCode.orEmpty()

    private companion object {
        const val GARAGE = "garage"
        const val PAST_CALLS = "past-calls"
        const val LOGS = "logs"
        const val MEMORY = "memory"
        const val UNREADABLE = "unreadable.json"
        const val DEMO_VOICE = "demo_voice"
    }
}
