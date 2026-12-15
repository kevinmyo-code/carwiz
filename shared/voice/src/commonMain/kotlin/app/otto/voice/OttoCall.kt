package app.otto.voice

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
    log: VoiceLog,
    zone: () -> TimeZone,
    clock: TimeSource = TimeSource.Monotonic,
    start: CallCar = CallCar.Garage,
    choice: CarChoice = HeldCarChoice(start.pick),
) {
    private val carTools = CallCarTools(car, guestReads, zone, start = start, choice = choice)
    private val started = clock.markNow()
    @Volatile private var lasted: Duration? = null
    private val recentMarks = RecentTurnMarks()
    private val markLog = TurnMarkLog(log)
    private val tools = MutableStateFlow<Set<String>>(emptySet())
    private val timer = TurnTimer(clock) { mark ->
        markLog.mark(mark)
        recentMarks.mark(mark)
        if (mark is TurnMark.ToolArgs) tools.update { it + mark.tool }
    }
    private val watch = DriveCallWatch()
    private val issues = KnownIssues(LoggedKnowledge(knowledge, log, clock))
    private val modes = AudioModeSwitch(first, audio.routing, audio.microphone, vendors.textToSpeech, audio.speaker, log, audio.bluetooth.value)
    private val coordinator = CallCoordinator(
        modes.microphone,
        TurnDetector(vendors.voiceActivity, vendors.turnEndModel, timer, modes.mutes),
        vendors.speechToText,
        ModelAndTools(
            vendors.model, carTools, issues, timer, vendors.consultant, log, SaveConfirmations(clips.random),
            FeedbackTool(vendors.feedback, recentMarks, log),
            zone,
            watch,
        ),
        SentenceSpeech(modes.textToSpeech, modes.speaker, clips, timer),
        memory,
        timer,
        textOnly = { !modes.mode.value.spoken },
    )

    val car: String? get() = carTools.recorded()
    val state: StateFlow<CallState> = coordinator.state
    val transcript: StateFlow<List<TranscriptLine>> = coordinator.transcript
    val mode: StateFlow<AudioMode> = modes.mode
    val onHold: StateFlow<HoldCause?> = modes.onHold
    val muted: StateFlow<Boolean> = modes.muted
    val voiceMode: StateFlow<AudioMode> = modes.voiceMode

    suspend fun run() {
        val looking = SupervisorJob(currentCoroutineContext()[Job])
        try {
            CoroutineScope(currentCoroutineContext() + looking).launch(start = CoroutineStart.UNDISPATCHED) { audio.bluetoothRefusals.collect { modes.bluetoothRefused() } }
            CoroutineScope(currentCoroutineContext() + looking).launch(start = CoroutineStart.UNDISPATCHED) { carTools.alerts.collect(::noticeIfSpoken) }
            modes.begin()
            CoroutineScope(currentCoroutineContext() + looking).launch(start = CoroutineStart.UNDISPATCHED) { audio.holds.collect(::follow) }
            CoroutineScope(currentCoroutineContext() + looking).launch(start = CoroutineStart.UNDISPATCHED) { audio.bluetooth.collect(modes::bluetooth) }
            issues.want(carTools.car())
            CoroutineScope(currentCoroutineContext() + looking).launch { issues.keepLooking() }
            coordinator.call()
        } finally {
            looking.cancel()
            lasted = started.elapsedNow()
            modes.end()
        }
    }

    private fun noticeIfSpoken(raised: RaisedAlert) {
        if (watch.speaks(raised.alert)) coordinator.alerted(raised, promised = speaks(raised.alert))
    }

    fun speaks(alert: CarAlert): Boolean = modes.mode.value.spoken && modes.onHold.value == null && carTools.onGarageCar && watch.speaks(alert)

    private fun follow(hold: CallHold) {
        when (hold) {
            is CallHold.Held -> if (modes.hold(hold.cause)) coordinator.hold()
            CallHold.Released -> if (modes.resume()) coordinator.resume()
        }
    }

    fun length(): Duration = lasted ?: started.elapsedNow()

    fun toolsRan(): List<String> = tools.value.toList()

    fun type(text: String) = coordinator.type(text)

    fun inject(words: String) = coordinator.inject(words)

    fun show(photo: Photo) = coordinator.show(photo)

    fun bluetoothAllowed() = coordinator.notice(ModelMessage.AppNoticed.BluetoothAllowed)

    fun switchTo(mode: AudioMode) = modes.switchTo(mode)

    fun mute(on: Boolean) = modes.mute(on)
}
