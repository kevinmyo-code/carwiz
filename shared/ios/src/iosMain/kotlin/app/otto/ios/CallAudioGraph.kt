package app.otto.ios

import app.otto.voice.Playback
import app.otto.voice.ReplyAudio
import app.otto.voice.VoiceLog
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioUnitTimePitch

@OptIn(ExperimentalForeignApi::class)
internal class CallAudioGraph(private val log: VoiceLog) {
    private val lock = SynchronizedObject()
    val engine = AVAudioEngine()
    val player = AVAudioPlayerNode()
    private val pace = AVAudioUnitTimePitch().apply {
        rate = Playback.SPEED
        pitch = KEPT_PITCH_CENTS
    }
    private val replyFormat = AVAudioFormat(standardFormatWithSampleRate = ReplyAudio.SAMPLE_RATE_HZ.toDouble(), channels = 1u)

    init {
        try {
            tried("turning on echo cancellation") { engine.inputNode.setVoiceProcessingEnabled(true, it) }
        } catch (e: IllegalStateException) {
            log.write("echo cancellation off: ${e.message}")
        }
        engine.attachNode(player)
        engine.attachNode(pace)
        engine.connect(player, to = pace, format = replyFormat)
        engine.connect(pace, to = engine.mainMixerNode, format = replyFormat)
    }

    fun start() = synchronized(lock) {
        if (engine.running) return@synchronized
        engine.prepare()
        tried("starting the audio engine") { engine.startAndReturnError(it) }
        log.write("audio engine on")
    }

    fun stop() = synchronized(lock) {
        if (!engine.running) return@synchronized
        player.stop()
        engine.stop()
        log.write("audio engine off")
    }

    fun replyBuffer(pcm: ShortArray): AVAudioPCMBuffer {
        val buffer = AVAudioPCMBuffer(pCMFormat = replyFormat, frameCapacity = pcm.size.toUInt())
        buffer.frameLength = pcm.size.toUInt()
        val channel = checkNotNull(buffer.floatChannelData?.get(0)) { "the reply buffer has no channel" }
        pcm.forEachIndexed { i, sample -> channel[i] = sample.toFloat() / FULL_SCALE }
        return buffer
    }

    private companion object {
        const val FULL_SCALE = 32_768f
        const val KEPT_PITCH_CENTS = 0f
    }
}
