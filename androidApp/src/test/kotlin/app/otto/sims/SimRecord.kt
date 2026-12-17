package app.otto.sims

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

data class SimToolCall(val name: String, val arguments: Map<String, String>)

data class SimTurnRecord(val user: String, val reply: String, val calls: List<SimToolCall>, val answers: List<String>, val failure: String?)

data class SimRecord(val opening: String?, val turns: List<SimTurnRecord>, val afterFailures: List<String>, val trouble: String? = null) {
    val failures: List<String>
        get() = listOfNotNull(trouble) + turns.mapIndexedNotNull { index, turn -> turn.failure?.let { "turn ${index + 1}: $it" } } + afterFailures.map { "after: $it" }

    val passed: Boolean get() = failures.isEmpty()

    fun json(): JsonObject = buildJsonObject {
        put("passed", passed)
        putJsonArray("failures") { failures.forEach { add(it) } }
        opening?.let { put("opening", it) }
        putJsonArray("turns") {
            turns.forEach { turn ->
                addJsonObject {
                    put("user", turn.user)
                    put("otto", turn.reply)
                    putJsonArray("calls") {
                        turn.calls.forEach { call ->
                            addJsonObject {
                                put("tool", call.name)
                                putJsonObject("args") { call.arguments.forEach { (key, value) -> put(key, value) } }
                            }
                        }
                    }
                    putJsonArray("answers") { turn.answers.forEach { add(it) } }
                    turn.failure?.let { put("failure", it) }
                }
            }
        }
    }
}
