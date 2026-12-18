package app.otto.voice.turn

import app.otto.voice.AudioWindow
import app.otto.voice.VoiceActivity
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SileroVoiceActivity(private val model: Deferred<SileroModel>) : VoiceActivity {
    private var state = FloatArray(SileroModel.STATE_SIZE)
    private val audio = FloatArray(SileroModel.CONTEXT + AudioWindow.SAMPLES)

    override suspend fun speechProbability(window: AudioWindow): Float {
        val silero = model.await()
        return withContext(Dispatchers.Default) { score(silero, window) }
    }

    private fun score(silero: SileroModel, window: AudioWindow): Float {
        window.pcm.forEachIndexed { i, sample -> audio[SileroModel.CONTEXT + i] = sample.toUnitFloat() }
        val step = silero.run(audio, state)
        state = step.state
        audio.copyInto(audio, 0, AudioWindow.SAMPLES)
        return step.speech
    }
}
