package app.otto.voice

interface TurnListener {
    suspend fun startTurn(): Boolean

    suspend fun hear(window: AudioWindow)

    suspend fun overScore(): Float
}
