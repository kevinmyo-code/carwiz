package app.otto.voice

import kotlin.random.Random
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.StateFlow

class OttoCall(
    first: AudioMode,
    audio: CallAudio,
    vendors: VoiceVendors,
    car: CarTools,
    memory: Memory,
    log: VoiceLog,
    clock: TimeSource = TimeSource.Monotonic,
    random: Random = Random.Default,
) {
    private val timer = TurnTimer(clock, TurnMarkLog(log))
    private val modes = AudioModeSwitch(first, audio.routing, audio.microphone, vendors.textToSpeech, audio.speaker)
    private val coordinator = CallCoordinator(
        modes.microphone,
        TurnDetector(vendors.voiceActivity, vendors.turnEndModel, timer),
        vendors.speechToText,
        ModelAndTools(vendors.model, car, timer),
        SentenceSpeech(modes.textToSpeech, modes.speaker, ClipPicker(vendors.clips, random), timer),
        memory,
        timer,
    )

    val state: StateFlow<CallState> = coordinator.state
    val transcript: StateFlow<List<TranscriptLine>> = coordinator.transcript
    val mode: StateFlow<AudioMode> = modes.mode

    suspend fun run() {
        modes.begin()
        try {
            coordinator.call()
        } finally {
            modes.end()
        }
    }

    fun type(text: String) = coordinator.type(text)

    fun show(photo: Photo) = coordinator.show(photo)

    fun switchTo(mode: AudioMode) = modes.switchTo(mode)
}
