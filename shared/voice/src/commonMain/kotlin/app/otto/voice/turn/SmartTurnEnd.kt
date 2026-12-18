package app.otto.voice.turn

import app.otto.voice.AudioWindow
import app.otto.voice.TurnEndModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmartTurnEnd(private val model: Deferred<SmartTurnModel>) : TurnEndModel {
    private val inference = Dispatchers.Default.limitedParallelism(1)
    private val features = WhisperLogMel()

    override suspend fun finishedScore(turn: List<AudioWindow>): Float {
        val smartTurn = model.await()
        return withContext(inference) { smartTurn.finished(features.extract(lastSeconds(turn))) }
    }

    private fun lastSeconds(turn: List<AudioWindow>): FloatArray {
        val total = turn.sumOf { it.pcm.size }
        val audio = FloatArray(minOf(total, WhisperLogMel.N_SAMPLES))
        var skip = total - audio.size
        var at = 0
        for (window in turn) {
            for (sample in window.pcm) {
                if (skip > 0) skip-- else audio[at++] = sample.toUnitFloat()
            }
        }
        return audio
    }
}
