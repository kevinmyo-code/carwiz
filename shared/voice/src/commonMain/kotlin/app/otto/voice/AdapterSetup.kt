package app.otto.voice

interface AdapterSetup {
    suspend fun connect(): SetupResult

    fun due(trigger: SetupTrigger): Boolean = false

    suspend fun owed(trigger: SetupTrigger): SetupResult? = null
}

sealed interface SetupResult {
    data class Connected(val adapter: String?, val codes: List<CarCode>, val switchedTo: String? = null) : SetupResult

    data class NeedsName(val adapter: String?, val codes: List<CarCode>?, val found: AdapterReads.UnknownCar? = null) : SetupResult

    data class StillTrying(val stage: SetupStage) : SetupResult

    data class Stopped(val reason: SetupStop) : SetupResult
}

enum class SetupStage { Searching, Reading }
