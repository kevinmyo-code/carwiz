package app.otto.gemini

import app.otto.voice.ReplyAudio
import app.otto.voice.TextToSpeech
import app.otto.voice.Tone
import app.otto.voice.VoiceLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class GeminiTextToSpeech(private val gemini: GeminiStream, private val counting: CoroutineScope, private val log: VoiceLog) : TextToSpeech {
    private var styled = true

    override suspend fun warmUp() {
        gemini.warmUp()
    }

    override fun speak(sentence: String, tone: Tone): Flow<ReplyAudio> = flow {
        val count = counting.async(start = CoroutineStart.UNDISPATCHED) { runCatching { gemini.countTurn() } }
        coroutineScope {
            val refusal = launch(start = CoroutineStart.UNDISPATCHED) { count.await().getOrThrow() }
            emitAll(if (styled) styledAudio(sentence, tone) else audioOf(sentence, style = null))
            refusal.cancel()
        }
    }

    private fun styledAudio(sentence: String, tone: Tone): Flow<ReplyAudio> = flow {
        var heard = false
        val styledOrPlain = audioOf(sentence, GeminiToneStyle.of(tone)).onEach { heard = true }.catch { refused ->
            if (heard || (refused as? GeminiFailed)?.status != BAD_REQUEST) throw refused
            emitAll(audioOf(sentence, style = null).onEach { styleOff(tone) })
        }
        emitAll(styledOrPlain)
    }

    private fun styleOff(tone: Tone) {
        if (!styled) return
        styled = false
        log.write("tts_style_refused tone=${tone.word}")
    }

    private fun audioOf(sentence: String, style: String?): Flow<ReplyAudio> = flow {
        val samples = SampleJoiner()
        var sentAudio = false
        var finishReason: String? = null
        gemini.events(GeminiSpeechWire.MODEL, GeminiSpeechWire.body(sentence, style)).collect { event ->
            for (audio in GeminiSpeechWire.audioOf(event)) {
                if (audio.rateHz != ReplyAudio.SAMPLE_RATE_HZ) {
                    throw GeminiFailed("text to speech sent ${audio.rateHz} Hz audio, the speaker plays ${ReplyAudio.SAMPLE_RATE_HZ} Hz")
                }
                samples.join(audio.bytes).takeIf { it.isNotEmpty() }?.let {
                    emit(ReplyAudio(it))
                    sentAudio = true
                }
            }
            finishReason = GeminiSpeechWire.finishReasonOf(event) ?: finishReason
        }
        if (samples.halfSampleLeft) throw GeminiFailed("text to speech audio ended mid-sample")
        if (!sentAudio) throw GeminiFailed("text to speech sent no audio, finish reason ${finishReason ?: "none"}")
    }

    private class SampleJoiner {
        private var carried: Byte? = null
        val halfSampleLeft get() = carried != null

        fun join(bytes: ByteArray): ShortArray {
            val all = carried?.let { byteArrayOf(it) + bytes } ?: bytes
            carried = if (all.size % 2 == 1) all.last() else null
            return ShortArray(all.size / 2) { i -> ((all[2 * i].toInt() and BYTE) or (all[2 * i + 1].toInt() shl Byte.SIZE_BITS)).toShort() }
        }

        private companion object {
            const val BYTE = 0xFF
        }
    }

    private companion object {
        const val BAD_REQUEST = 400
    }
}
