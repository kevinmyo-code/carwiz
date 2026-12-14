package app.otto.gates

import app.otto.voice.ModelAndTools
import app.otto.voice.OttoTool
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object GateCases {
    const val FOLDER_PROPERTY = "otto.gates.cases"

    private val caseKeys = setOf("name", "about", "car", "history", "user", "turn", "carry_on", "expect", "min_passes")

    private val callKeys = setOf("tool", "args", "response")

    private val replayable = OttoTool.entries.map { it.toolName }.toSet() - setOf(OttoTool.Consult.toolName, OttoTool.SendFeedback.toolName)

    fun all(): List<GateCase> {
        val folder = File(requireNotNull(System.getProperty(FOLDER_PROPERTY)) { "the test task sets $FOLDER_PROPERTY to tools/gates/cases" })
        val files = folder.listFiles { file -> file.extension == "json" }.orEmpty().sortedBy { it.name }
        require(files.isNotEmpty()) { "no gate case in $folder" }
        return files.map { parse(it.nameWithoutExtension, it.readText()) }
    }

    fun parse(fileName: String, text: String): GateCase {
        val case = Json.parseToJsonElement(text).jsonObject
        val name = case.text("name")
        require(name == fileName) { "$fileName.json names its case $name; name the file after the case" }
        return try {
            val unknown = case.keys - caseKeys
            require(unknown.isEmpty()) { "a case holds only ${caseKeys.joinToString()}, not ${unknown.sorted().joinToString()}" }
            val history = turns((case["history"] as? JsonArray).orEmpty().map { it.jsonObject })
            GateCase(name, GateCar.of(case.text("car")), history, case.text("user"), turn(case["turn"]), GateCarryOns.parse(case["carry_on"]))
        } catch (refused: IllegalArgumentException) {
            throw IllegalArgumentException("case $name: ${refused.message}", refused)
        }
    }

    private fun turns(steps: List<JsonObject>): List<GateTurn> {
        val turns = mutableListOf<GateTurn>()
        var user: String? = null
        val rounds = mutableListOf<GateRound>()
        fun close() {
            val said = requireNotNull(user) { "the history starts with Otto; start it with a user turn" }
            require(rounds.lastOrNull() is GateRound.Said) { "after \"$said\" Otto must end the turn with words, not a tool call" }
            require(rounds.size <= ModelAndTools.MAX_ROUNDS) { "after \"$said\" Otto takes ${rounds.size} rounds; a turn has at most ${ModelAndTools.MAX_ROUNDS}" }
            turns += GateTurn(said, rounds.toList())
            rounds.clear()
        }
        steps.forEach { step ->
            when {
                "user" in step -> {
                    if (user != null) close()
                    user = step.text("user")
                }
                "otto" in step -> rounds += GateRound.Said(step.text("otto"))
                "tool" in step -> rounds += call(step)
                else -> throw IllegalArgumentException("a history step needs user, otto or tool: $step")
            }
        }
        if (user != null) close()
        return turns
    }

    private fun turn(field: JsonElement?): List<GateRound.Called> {
        if (field == null) return emptyList()
        val steps = requireNotNull(field as? JsonArray) { "\"turn\" must be a list of tool steps" }.map { it.jsonObject }
        require(steps.isNotEmpty()) { "\"turn\" is empty; leave it out, or list the tool steps that follow the user's words" }
        val most = ModelAndTools.MAX_ROUNDS - 1
        require(steps.size <= most) { "\"turn\" has ${steps.size} tool steps, but Otto must speak by round ${ModelAndTools.MAX_ROUNDS}, so it has at most $most" }
        return steps.map { step ->
            require("otto" !in step) { "\"turn\" stops where Otto must speak, so it holds tool steps only, not $step" }
            call(step)
        }
    }

    private fun call(step: JsonObject): GateRound.Called {
        val unknown = step.keys - callKeys
        require(unknown.isEmpty()) { "a tool step holds only ${callKeys.joinToString()}, not ${unknown.sorted().joinToString()}: $step" }
        val tool = step.text("tool")
        require(tool in replayable) { "the dumper cannot replay a call to $tool; it replays ${replayable.sorted().joinToString()}" }
        return GateRound.Called(tool, (step["args"] as? JsonObject) ?: JsonObject(emptyMap()), step.text("response"))
    }

    private fun JsonObject.text(field: String): String =
        requireNotNull(this[field]?.jsonPrimitive?.takeIf { it.isString }?.content) { "\"$field\" must be text" }
}
