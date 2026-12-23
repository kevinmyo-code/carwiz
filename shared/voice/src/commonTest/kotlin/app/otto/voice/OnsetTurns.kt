package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

class OnsetTurns(private val speech: List<LongRange>, private val endsAtMs: Long) : TurnDetection {
    override fun events(windows: Flow<AudioWindow>, playing: () -> Boolean): Flow<TurnEvent> = channelFlow {
        launch { windows.collect {} }
        var nowMs = 0L
        for (said in speech.sortedBy { it.first }) {
            delay(said.first - nowMs)
            send(TurnEvent.UserStarted(via = if (playing()) TurnStartVia.Gate else TurnStartVia.Vad))
            delay(minOf(TALKED_OVER_MS, said.last - said.first))
            if (playing() && said.last - said.first >= TALKED_OVER_MS) send(TurnEvent.BargeIn)
            delay(maxOf(0, said.last - said.first - TALKED_OVER_MS))
            send(TurnEvent.UserFinished(TurnEndReason.Early))
            nowMs = said.last
        }
        delay(endsAtMs - nowMs)
    }

    companion object {
        const val TALKED_OVER_MS = BargeInGate.SUSTAIN_MS.toLong()
    }
}
