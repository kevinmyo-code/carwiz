package app.otto.voice

import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class OttoCall(
    first: AudioMode,
    audio: CallAudio,
    vendors: VoiceVendors,
    clips: ClipPicker,
    car: CarTools,
    knowledge: VehicleKnowledge,
    memory: Memory,
    log: VoiceLog,
    clock: TimeSource = TimeSource.Monotonic,
) {
    private val started = clock.markNow()
    @Volatile private var lasted: Duration? = null
    private val timer = TurnTimer(clock, TurnMarkLog(log))
    private val carTools = car
    private val issues = KnownIssues(knowledge)
    private val modes = AudioModeSwitch(first, audio.routing, audio.microphone, vendors.textToSpeech, audio.speaker)
    private val coordinator = CallCoordinator(
        modes.microphone,
        TurnDetector(vendors.voiceActivity, vendors.turnEndModel, timer),
        vendors.speechToText,
        ModelAndTools(vendors.model, car, issues, timer),
        SentenceSpeech(modes.textToSpeech, modes.speaker, clips, timer),
        memory,
        timer,
    )

    val car: String? = car.car().name
    val state: StateFlow<CallState> = coordinator.state
    val transcript: StateFlow<List<TranscriptLine>> = coordinator.transcript
    val mode: StateFlow<AudioMode> = modes.mode

    suspend fun run() {
        modes.begin()
        try {
            coroutineScope {
                issues.want(carTools.car())
                val looking = launch { issues.keepLooking() }
                coordinator.call()
                looking.cancel()
            }
        } finally {
            lasted = started.elapsedNow()
            modes.end()
        }
    }

    fun length(): Duration = lasted ?: started.elapsedNow()

    fun type(text: String) = coordinator.type(text)

    fun show(photo: Photo) = coordinator.show(photo)

    fun switchTo(mode: AudioMode) = modes.switchTo(mode)
}
