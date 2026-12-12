package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

class ScriptedTurns(private vararg val script: Pair<Long, TurnEvent>) : TurnDetection {
    override fun events(windows: Flow<AudioWindow>, playing: () -> Boolean): Flow<TurnEvent> = channelFlow {
        launch { windows.collect {} }
        var nowMs = 0L
        for ((atMs, event) in script) {
            delay(atMs - nowMs)
            nowMs = atMs
            send(event)
        }
    }
}
