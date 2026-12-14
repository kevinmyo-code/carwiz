package app.otto.gates

import kotlinx.serialization.json.JsonObject

data class GateCase(val name: String, val car: GateCar, val history: List<GateTurn>, val user: String, val turn: List<GateRound.Called>)

data class GateTurn(val user: String, val rounds: List<GateRound>)

sealed interface GateRound {
    data class Said(val text: String) : GateRound

    data class Called(val tool: String, val args: JsonObject, val response: String) : GateRound
}
