package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class AudioModeSwitch(
    first: AudioMode,
    private val routing: AudioRouting,
    private val mic: Microphone,
    private val voice: TextToSpeech,
    private val out: Speaker,
    private val log: VoiceLog,
    bluetoothAtStart: Boolean = false,
) : LineControl {
    private val current = MutableStateFlow(first)
    override val mode: StateFlow<AudioMode> = current.asStateFlow()
    private val held = MutableStateFlow<HoldCause?>(null)
    val onHold: StateFlow<HoldCause?> = held.asStateFlow()
    private val micOff = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = micOff.asStateFlow()
    val mutes: Flow<Unit> = micOff.drop(1).filter { it }.map {}
    private var bluetoothSeen = bluetoothAtStart
    private val voiceWay = MutableStateFlow(AudioMode.Speaker.afterBluetooth(bluetoothSeen))
    val voiceMode: StateFlow<AudioMode> = voiceWay.asStateFlow()
    private val spoken: Boolean get() = current.value.spoken && held.value == null
    val lineMic: LineMic get() = lineMic(current.value, held.value, micOff.value)
    private var rerouteOnResume = false
    private var ended = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val microphone = Microphone {
        combine(current, held, micOff) { mode, cause, muted -> lineMic(mode, cause, muted) == LineMic.Open }
            .distinctUntilChanged()
            .flatMapLatest { on -> if (on) mic.windows() else emptyFlow() }
    }

    val textToSpeech = object : TextToSpeech {
        override suspend fun warmUp() = voice.warmUp()

        override fun speak(sentence: String, tone: Tone): Flow<ReplyAudio> = if (spoken) voice.speak(sentence, tone) else emptyFlow()

        override val writing: WrittenSpeech? = voice.writing?.let { written -> WrittenSpeech { pieces, tone -> if (spoken) written.speak(pieces, tone) else emptyFlow() } }

        override fun close() = voice.close()
    }

    val speaker = object : Speaker {
        override val playing: Boolean get() = spoken && out.playing

        override val untilQuiet: Duration get() = if (spoken) out.untilQuiet else Duration.ZERO

        override fun play(clip: Clip) {
            if (spoken) out.play(clip)
        }

        override fun play(audio: ReplyAudio) {
            if (spoken) out.play(audio)
        }

        override fun stop() = out.stop()
    }

    fun begin() {
        if (bluetoothSeen) current.value = current.value.afterBluetooth(connected = true)
        if (routing.route(current.value)) return
        routing.route(AudioMode.ChatOnly)
        current.value = AudioMode.ChatOnly
    }

    override fun switchTo(mode: AudioMode) {
        if (ended) return
        if (!routing.route(mode)) {
            routing.route(current.value)
            return
        }
        current.value = mode
        if (!mode.spoken) out.stop()
    }

    override fun mute(on: Boolean) {
        if (ended || micOff.value == on) return
        micOff.value = on
        log.write(if (on) "mute_on" else "mute_off")
    }

    fun bluetooth(connected: Boolean) {
        if (ended || connected == bluetoothSeen) return
        bluetoothSeen = connected
        voiceWay.value = AudioMode.Speaker.afterBluetooth(connected)
        val next = current.value.afterBluetooth(connected)
        if (!next.spoken || next == current.value && next == AudioMode.Speaker) return
        if (held.value == null) return switchTo(next)
        current.value = next
        rerouteOnResume = true
    }

    fun bluetoothRefused() {
        if (ended || current.value != AudioMode.Handset) return
        if (held.value == null) return switchTo(AudioMode.Speaker)
        current.value = AudioMode.Speaker
        rerouteOnResume = true
    }

    fun hold(cause: HoldCause): Boolean {
        if (ended) return false
        val holding = held.value != null
        held.value = cause
        if (holding) return false
        out.stop()
        log.write("hold_start reason=${cause.wire}")
        return true
    }

    fun resume(): Boolean {
        if (ended || held.value == null) return false
        held.value = null
        log.write("hold_end reason=gain")
        if (rerouteOnResume) {
            rerouteOnResume = false
            routing.route(current.value)
        }
        return true
    }

    private fun lineMic(mode: AudioMode, cause: HoldCause?, muted: Boolean): LineMic = when {
        cause != null -> LineMic.OnHold
        mode.spoken && !muted -> LineMic.Open
        else -> LineMic.Off
    }

    fun end() {
        ended = true
        if (held.value != null) log.write("hold_end reason=call_end")
        voice.close()
        routing.release()
    }
}
