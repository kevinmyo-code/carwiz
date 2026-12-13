package app.otto.ios

import app.otto.voice.AudioWindow
import app.otto.voice.TurnEndModel

internal object MissingTurnEndModel : TurnEndModel {
    override suspend fun finishedScore(turn: List<AudioWindow>): Float =
        throw UnsupportedOperationException("the iPhone app has no turn-end model yet, so a turn ends after a set silence")
}
