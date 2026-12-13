package app.otto.ios

import app.otto.voice.AudioWindow
import app.otto.voice.MicWindows
import app.otto.voice.Microphone
import app.otto.voice.VoiceLog
import kotlin.time.TimeSource
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import platform.AVFAudio.AVAudioPCMBuffer

internal class AvAudioMicrophone(private val graph: CallAudioGraph, private val log: VoiceLog) : Microphone {
    override fun windows(): Flow<AudioWindow> = callbackFlow {
        val input = graph.engine.inputNode
        val format = input.outputFormatForBus(BUS)
        val windows = MicWindows(format.sampleRate.toInt())
        input.installTapOnBus(BUS, TAP_FRAMES, format) { buffer, _ ->
            buffer?.firstChannel()?.let { samples -> windows.feed(samples, TimeSource.Monotonic.markNow()).forEach { trySend(it) } }
        }
        try {
            graph.start()
        } catch (e: IllegalStateException) {
            input.removeTapOnBus(BUS)
            throw e
        }
        log.write("mic on rate=${format.sampleRate.toInt()} window=${AudioWindow.SAMPLES}")
        awaitClose {
            input.removeTapOnBus(BUS)
            graph.stop()
            log.write("mic off")
        }
    }.buffer(Channel.UNLIMITED)

    @OptIn(ExperimentalForeignApi::class)
    private fun AVAudioPCMBuffer.firstChannel(): FloatArray? {
        val channel = floatChannelData?.get(0) ?: return null
        return FloatArray(frameLength.toInt()) { channel[it] }
    }

    private companion object {
        const val BUS = 0uL
        const val TAP_FRAMES = 1_024u
    }
}
