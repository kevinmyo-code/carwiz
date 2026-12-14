package app.otto.gates

import app.otto.voice.SetupResult
import app.otto.voice.SetupStop
import kotlinx.serialization.json.JsonObject

data class GateCase(
    val name: String,
    val car: GateCar,
    val history: List<GateTurn>,
    val user: String,
    val turn: List<GateRound.Called>,
    val carryOn: GateCarryOn?,
)

data class GateTurn(val user: String, val rounds: List<GateRound>)

sealed interface GateRound {
    data class Said(val text: String) : GateRound

    data class Called(val tool: String, val args: JsonObject, val response: String) : GateRound
}

data class GateCarryOn(val stoppedOn: SetupStop, val then: SetupResult)
