package app.otto.voice

fun interface TurnEndModel {
    suspend fun finishedScore(turn: List<AudioWindow>): Float
}
