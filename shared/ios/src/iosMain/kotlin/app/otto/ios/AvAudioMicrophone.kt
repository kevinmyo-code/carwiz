package app.otto.ios

import app.otto.voice.AudioWindow
import app.otto.voice.MicWindows
import app.otto.voice.Microphone
import app.otto.voice.VoiceLog
import kotlin.time.TimeSource
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import platform.AVFAudio.AVAudioEngineConfigurationChangeNotification
import platform.AVFAudio.AVAudioPCMBuffer
import platform.Foundation.NSNotificationCenter

internal class AvAudioMicrophone(private val graph: CallAudioGraph, private val log: VoiceLog) : Microphone {
    override fun windows(): Flow<AudioWindow> = callbackFlow {
        val input = graph.engine.inputNode
        check(tap()) { "the mic has no input to listen on" }
        try {
            graph.start()
        } catch (e: IllegalStateException) {
            input.removeTapOnBus(BUS)
            throw e
        }
        val routeChanges = NSNotificationCenter.defaultCenter.addObserverForName(AVAudioEngineConfigurationChangeNotification, graph.engine, null) { _ ->
            input.removeTapOnBus(BUS)
            if (tap()) {
                try {
                    graph.start()
                } catch (e: IllegalStateException) {
                    log.write("mic waits for the audio to come back: ${e.message}")
                }
            }
        }
        awaitClose {
            NSNotificationCenter.defaultCenter.removeObserver(routeChanges)
            input.removeTapOnBus(BUS)
            log.write("mic off")
        }
    }.buffer(Channel.UNLIMITED)

    private fun ProducerScope<AudioWindow>.tap(): Boolean {
        val input = graph.engine.inputNode
        val format = input.outputFormatForBus(BUS)
        val windows = MicWindows.forInput(format.sampleRate.toInt(), format.channelCount.toInt())
        if (windows == null) {
            log.write("MIC HAS NO INPUT rate=${format.sampleRate.toInt()} channels=${format.channelCount}, so it waits for the next route change")
            return false
        }
        input.installTapOnBus(BUS, TAP_FRAMES, format) { buffer, _ ->
            buffer?.firstChannel()?.let { samples -> windows.feed(samples, TimeSource.Monotonic.markNow()).forEach { trySend(it) } }
        }
        log.write("mic on rate=${format.sampleRate.toInt()} window=${AudioWindow.SAMPLES}")
        return true
    }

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
