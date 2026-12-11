package app.otto.voice.demo

import app.otto.voice.AudioWindow
import app.otto.voice.TurnEndModel

class FixedTurnEnd : TurnEndModel {
    override suspend fun finishedScore(turn: List<AudioWindow>): Float = FINISHED

    private companion object {
        const val FINISHED = 0.6f
    }
}
