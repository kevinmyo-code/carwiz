package app.otto.voice.turn

interface TurnModelLoader {
    fun silero(path: String, threads: Int): SileroModel

    fun smartTurn(path: String, threads: Int): SmartTurnModel

    fun turnOne(path: String, threads: Int): TurnOneModel
}
