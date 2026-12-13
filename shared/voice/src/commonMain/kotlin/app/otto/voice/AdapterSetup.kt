package app.otto.voice

interface AdapterSetup {
    suspend fun connect(): SetupResult
}

sealed interface SetupResult {
    data class Connected(val adapter: String?, val codes: List<CarCode>) : SetupResult

    data class NeedsName(val adapter: String?, val codes: List<CarCode>?) : SetupResult

    data class StillTrying(val stage: SetupStage) : SetupResult

    data class Stopped(val reason: SetupStop) : SetupResult
}

enum class SetupStage { Searching, Reading }
