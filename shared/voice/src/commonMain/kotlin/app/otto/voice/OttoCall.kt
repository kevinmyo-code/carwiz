package app.otto.voice

import app.otto.voice.demo.NoAppControl
import app.otto.voice.demo.NoBuildFactsBook
import app.otto.voice.demo.NoFeedbackBox
import app.otto.voice.demo.NoForgetDesk
import app.otto.voice.demo.NoIntro
import app.otto.voice.demo.NoNameBook
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

class OttoCall(
    first: AudioMode,
    private val audio: CallAudio,
    vendors: VoiceVendors,
    clips: ClipPicker,
    car: CarTools,
    guestReads: GuestReads,
    knowledge: VehicleKnowledge,
    memory: Memory,
    private val log: CallLog,
    zone: () -> TimeZone,
    clock: TimeSource = TimeSource.Monotonic,
    start: CallCar = CallCar.Garage,
    choice: CarChoice = HeldCarChoice(start.pick),
    intro: IntroBook = NoIntro,
    names: NameBook = NoNameBook,
    builds: BuildFactsBook = NoBuildFactsBook,
    guests: GuestBook = HeldGuest((start as? CallCar.Guest)?.car ?: GuestCar.NoDetails),
    app: AppControl = NoAppControl,
    forget: ForgetDesk = NoForgetDesk,
    reports: FeedbackBox = NoFeedbackBox,
) {
    private val alertCap = vendors.alertCap
    private val carTools = CallCarTools(car, guestReads, zone, start = start, choice = choice, guests = guests)

    init {
        vendors.speechToText.listenFor { ExpectedWords.of(carTools.car()) }
    }

    private val started = clock.markNow()
    @Volatile private var lasted: Duration? = null
    private val recentMarks = RecentTurnMarks()
    private val markLog = TurnMarkLog(log::debugOnly)
    private val recordedMarks = TurnMarkLog.withFullArgs(log::record)
    private val tools = MutableStateFlow<Set<String>>(emptySet())
    private val answers = ToolAnswerLog()
    @Volatile private var startCar: CallStartCar? = null
    private val timer = TurnTimer(clock) { mark ->
        markLog.mark(mark)
        recordedMarks.mark(mark)
        recentMarks.mark(mark)
        if (mark is TurnMark.ToolArgs) tools.update { it + mark.tool }
        if (mark is TurnMark.ToolAnswered) answers.add(started.elapsedNow(), mark.tool, mark.answer)
    }
    private val watch = DriveCallWatch()
    private val cards: CallCards = CallCards({ coordinator.transcript.value.size }, vendors.voice)
    private val issues = KnownIssues(LoggedKnowledge(knowledge, log, clock), clock)
    private val words = WordsSoFar()
    private val modes = AudioModeSwitch(first, audio.routing, audio.microphone, vendors.textToSpeech, audio.speaker, log, audio.bluetooth.value)
    private val hangUp = CallHangUp()
    private val coordinator: CallCoordinator = CallCoordinator(
        modes.microphone,
        TurnDetector(vendors.voiceActivity, vendors.turnEndModel, timer, modes.mutes, words, vendors.turnListener),
        vendors.speechToText,
        ModelAndTools(
            vendors.model, carTools, issues, memory, timer, vendors.consultant, log, SaveConfirmations(clips.random),
            FeedbackTool(reports, recentMarks, log),
            zone,
            watch,
            cards,
            names,
            AppControlTool(app, modes, hangUp, carTools, log),
            forget,
            vendors.voice,
        ),
        SentenceSpeech(modes.textToSpeech, modes.speaker, clips, timer),
        timer,
        textOnly = { !modes.mode.value.spoken },
        intro = intro,
        guard = vendors.talkLedger?.let { CallGuard(it, zone, modes::lineMic) },
        words = words,
        alertAsked = { alertCap?.said(log) },
        builds = builds,
        hangUp = hangUp,
        accounts = vendors.accounts,
    )

    val car: String? get() = carTools.recorded()
    val state: StateFlow<CallState> = coordinator.state
    val stop: StateFlow<AccountStop?> = coordinator.stop
    val broken: StateFlow<CallBreak?> = coordinator.broken
    val transcript: StateFlow<List<TranscriptLine>> = coordinator.transcript
    val mode: StateFlow<AudioMode> = modes.mode
    val onHold: StateFlow<HoldCause?> = modes.onHold
    val muted: StateFlow<Boolean> = modes.muted
    val voiceMode: StateFlow<AudioMode> = modes.voiceMode
    val hungUp: StateFlow<Boolean> = hangUp.hungUp
    val deck: StateFlow<CardDeck> = cards.deck

    suspend fun run(ask: CallAsk? = null) {
        val looking = SupervisorJob(currentCoroutineContext()[Job])
        try {
            CoroutineScope(currentCoroutineContext() + looking).launch(start = CoroutineStart.UNDISPATCHED) { audio.bluetoothRefusals.collect { modes.bluetoothRefused() } }
            modes.begin()
            CoroutineScope(currentCoroutineContext() + looking).launch(start = CoroutineStart.UNDISPATCHED) { audio.holds.collect(::follow) }
            CoroutineScope(currentCoroutineContext() + looking).launch(start = CoroutineStart.UNDISPATCHED) { audio.bluetooth.collect(modes::bluetooth) }
            startCar = CallStartCar.of(carTools.car())
            issues.want(carTools.car())
            CoroutineScope(currentCoroutineContext() + looking).launch { issues.keepLooking() }
            CoroutineScope(currentCoroutineContext() + looking).launch { cards.keepFresh(carTools::live, carTools::cardOwner) }
            coordinator.call(ask)
        } finally {
            looking.cancel()
            cards.ended()
            lasted = started.elapsedNow()
            modes.end()
        }
    }

    fun alerted(raised: RaisedAlert): AlertInCall {
        if (!carTools.onGarageCar || !watch.speaks(raised.alert) || alertCap?.open == false) return AlertInCall.NotSpoken
        val spoken = modes.mode.value.spoken && modes.onHold.value == null
        val queued = coordinator.alerted(raised, promised = spoken)
        return if (spoken && queued) AlertInCall.Spoken else AlertInCall.NotSpoken
    }

    private fun follow(hold: CallHold) {
        when (hold) {
            is CallHold.Held -> if (modes.hold(hold.cause)) coordinator.hold()
            CallHold.Released -> if (modes.resume()) coordinator.resume()
        }
    }

    fun length(): Duration = lasted ?: started.elapsedNow()

    fun carToRemember(): PastCallCar = carTools.carToRemember()

    fun toolsRan(): List<String> = tools.value.toList()

    fun logged(): List<LoggedLine> = log.lines()

    fun carAtStart(): CallStartCar? = startCar

    fun toolAnswers(): List<AnsweredTool> = answers.answers()

    fun type(text: String) = coordinator.type(text)

    fun inject(words: String) = coordinator.inject(words)

    fun show(photo: Photo) = coordinator.show(photo)

    fun bluetoothAllowed() = coordinator.notice(ModelMessage.AppNoticed.BluetoothAllowed)

    fun carMoved() = coordinator.carMoved()

    fun switchTo(mode: AudioMode) = modes.switchTo(mode)

    fun mute(on: Boolean) = modes.mute(on)
}
