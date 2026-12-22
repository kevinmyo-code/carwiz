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
            if (playing()) send(TurnEvent.BargeIn)
            send(TurnEvent.UserStarted())
            delay(said.last - said.first)
            send(TurnEvent.UserFinished(TurnEndReason.Early))
            nowMs = said.last
        }
        delay(endsAtMs - nowMs)
    }
}
