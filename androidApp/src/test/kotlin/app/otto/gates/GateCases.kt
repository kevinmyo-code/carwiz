package app.otto.gates

import app.otto.model.UserName
import app.otto.voice.CallCar
import app.otto.voice.CarAlert
import app.otto.voice.DriveCallWatch
import app.otto.voice.GuestCar
import app.otto.voice.LookUpsAhead
import app.otto.voice.ModelAndTools
import app.otto.voice.ModelMessage
import app.otto.voice.OttoTool
import app.otto.voice.OttoVoice
import app.otto.voice.ToolRoute
import app.otto.voice.id
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object GateCases {
    const val FOLDER_PROPERTY = "otto.gates.cases"

    private val caseKeys = setOf("name", "about", "car", "history", "user", "allowed", "turn", "looked_up", "carry_on", "guest_read", "start_on", "noticed", "recall", "user_name", "voice", "expect", "min_passes")

    private val callKeys = setOf("tool", "args", "response")

    private const val PARALLEL = "parallel"

    private const val HEARD = "heard"

    private const val CAR_MOVED = "car_moved"

    private val starts = mapOf("guest_unknown" to CallCar.Guest(GuestCar.NoDetails))

    private val appAnswered = OttoTool.entries.filter { it.route !is ToolRoute.Task }.map { it.toolName }.toSet()

    private val GUEST_READ = OttoTool.ConnectAdapter.toolName

    private val replayable = OttoTool.entries.map { it.toolName }.toSet() - OttoTool.Consult.toolName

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
            val steps = (case["history"] as? JsonArray).orEmpty().map { it.jsonObject }
            val opening = steps.takeWhile { it.keys == setOf("otto") }
            val history = turns(steps.drop(opening.size))
            val carryOn = GateCarryOns.parse(case["carry_on"])
            val turn = turn(case["turn"])
            val guestRead = case["guest_read"]?.let { GateGuestRead.of(case.text("guest_read")) }
            val readsTheGuest = (history.flatMap { it.rounds } + turn).filterIsInstance<GateRound.Called>().flatMap { it.calls }.any { it.response == null && it.tool == GUEST_READ }
            require(readsTheGuest == (guestRead != null)) { "a $GUEST_READ step with no response reads the guest car, so it and \"guest_read\" come together" }
            val car = GateCar.of(case.text("car"))
            require("recall" in case) { "a case needs \"recall\": \"off\" for a build with no memory, \"unreadable\", or what Otto remembers" }
            GateCase(name, car, history, ask(case, carryOn, history, turn), turn, lookedUp(case["looked_up"]), carryOn, GateRecalls.parse(case["recall"], car.snapshot.id), guestRead, start(case), opening.map { it.text("otto") }, userName(case), voice(case))
        } catch (refused: IllegalArgumentException) {
            throw IllegalArgumentException("case $name: ${refused.message}", refused)
        }
    }

    private fun userName(case: JsonObject): UserName = when (val named = case["user_name"]?.let { case.text("user_name") }) {
        null, DECLINED -> UserName.Declined
        NOT_ASKED -> UserName.NotAsked
        else -> requireNotNull(UserName.heard(named)) { "\"user_name\" is $NOT_ASKED, $DECLINED, or a name of at most ${UserName.MOST_CHARS} characters" }
    }

    private fun voice(case: JsonObject): OttoVoice {
        if ("voice" !in case) return OttoVoice.Standard
        return requireNotNull(OttoVoice.ofKey(case.text("voice"))) { "\"voice\" is one of ${OttoVoice.entries.joinToString { it.key }}" }
    }

    private const val NOT_ASKED = "not_asked"

    private const val DECLINED = "declined"

    private fun start(case: JsonObject): CallCar {
        if ("start_on" !in case) return CallCar.Garage
        val named = case.text("start_on")
        return requireNotNull(starts[named]) { "\"start_on\" is one of ${starts.keys.joinToString()}, not $named" }
    }

    private fun ask(case: JsonObject, carryOn: GateCarryOn?, history: List<GateTurn>, turn: List<GateRound.Called>): GateAsk {
        case["noticed"]?.let { return noticed(case, it, history, turn) }
        val allowed = case["allowed"] ?: return GateAsk.Said(requireNotNull(case["user"]?.let { case.text("user") }) { "a case needs \"user\", or \"allowed\": true for a turn where the user tapped Allow" })
        require(allowed == JsonPrimitive(true)) { "\"allowed\" must be true; leave it out for a final turn of user words" }
        require("user" !in case) { "\"allowed\" replaces \"user\": the user tapped Allow and said nothing, so keep one of them" }
        requireNotNull(carryOn) { "\"allowed\" needs \"carry_on\": the app answers a tap on Allow only when it owes a connect" }
        return GateAsk.Allowed
    }

    private fun noticed(case: JsonObject, field: JsonElement, history: List<GateTurn>, turn: List<GateRound.Called>): GateAsk.Noticed {
        require("user" !in case && "allowed" !in case) { "\"noticed\" replaces \"user\" and \"allowed\": the drive watch raised it and the user said nothing" }
        require(turn.isEmpty() && "carry_on" !in case) { "\"noticed\" is one round with no tools, so it takes no \"turn\" and no \"carry_on\"" }
        return GateAsk.Noticed(noticed(field, history))
    }

    private fun noticed(field: JsonElement, before: List<GateTurn>): ModelMessage.AppNoticed =
        if (field == JsonPrimitive(CAR_MOVED)) ModelMessage.AppNoticed.CarMoved else ModelMessage.AppNoticed.Drive(alerts(field, before))

    private fun alerts(field: JsonElement, before: List<GateTurn>): List<CarAlert> {
        val alerts = GateNotices.parse(field, GateBody.UNITS)
        val watching = before.flatMap { it.rounds }.filterIsInstance<GateRound.Called>().flatMap { it.calls }
            .lastOrNull { it.tool == OttoTool.WatchDrive.toolName }?.args?.get(DriveCallWatch.ARGUMENT) == JsonPrimitive(DriveCallWatch.ON)
        require(watching || alerts.all { it.kind.spokenUnasked }) { "only overheating speaks unasked, so the history turns ${OttoTool.WatchDrive.toolName} on first" }
        return alerts
    }

    private fun turns(steps: List<JsonObject>): List<GateTurn> {
        val turns = mutableListOf<GateTurn>()
        var asked: ModelMessage.FromUser? = null
        var heard: Int? = null
        val rounds = mutableListOf<GateRound>()
        fun close() {
            val said = when (val turn = requireNotNull(asked) { "the history starts with a tool call; start it with a user turn or Otto's opening words" }) {
                is ModelMessage.UserSaid -> turn.text
                else -> "the noticed turn"
            }
            require(rounds.lastOrNull().let { it is GateRound.Said || it is GateRound.AppSaid }) { "after \"$said\" Otto must end the turn with words, not a tool call" }
            require(rounds.count { it is GateRound.ByModel } <= ModelAndTools.MAX_ROUNDS) { "after \"$said\" Otto takes ${rounds.size} rounds; a turn has at most ${ModelAndTools.MAX_ROUNDS}" }
            require(asked !is ModelMessage.AppNoticed || rounds.size == 1) { "a noticed turn is one round with no tools, so Otto answers it with words only" }
            turns += GateTurn(requireNotNull(asked), rounds.toList(), heard)
            rounds.clear()
        }
        steps.forEach { step ->
            when {
                "user" in step -> {
                    if (asked != null) close()
                    asked = ModelMessage.UserSaid(step.text("user"))
                    heard = null
                }
                "noticed" in step -> {
                    if (asked != null) close()
                    require(step.keys - setOf("noticed", HEARD) == emptySet<String>()) { "a noticed step holds only noticed and $HEARD: $step" }
                    asked = noticed(requireNotNull(step["noticed"]), turns)
                    heard = step[HEARD]?.let { requireNotNull(it.jsonPrimitive.intOrNull?.takeIf { chars -> chars >= 0 }) { "\"$HEARD\" is how many characters of Otto's reply the user heard: $step" } }
                }
                "app" in step -> rounds += GateRound.AppSaid(step.text("app"))
                "otto" in step -> rounds += GateRound.Said(step.text("otto"))
                "tool" in step || PARALLEL in step -> rounds += called(step)
                else -> throw IllegalArgumentException("a history step needs user, noticed, otto, app, tool or $PARALLEL: $step")
            }
        }
        if (asked != null) close()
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
            called(step)
        }
    }

    private fun lookedUp(field: JsonElement?): List<GateCall> {
        if (field == null) return emptyList()
        val calls = requireNotNull(field as? JsonArray) { "\"looked_up\" must be a list of tool steps" }.map { call(it.jsonObject) }
        require(calls.isNotEmpty()) { "\"looked_up\" is empty; leave it out, or list what the app looks up before Otto's first round" }
        require(calls.all { it.tool in LookUpsAhead.TOOL_NAMES }) { "the app looks up only ${LookUpsAhead.TOOL_NAMES.joinToString()} before Otto's first round" }
        return calls
    }

    private fun called(step: JsonObject): GateRound.Called {
        val parallel = step[PARALLEL] ?: return GateRound.Called(listOf(call(step)))
        require(step.keys == setOf(PARALLEL)) { "a $PARALLEL step holds only $PARALLEL, the calls of one model step: $step" }
        val calls = requireNotNull(parallel as? JsonArray) { "\"$PARALLEL\" must be a list of tool steps: $step" }.map { it.jsonObject }
        require(calls.size >= 2) { "\"$PARALLEL\" holds ${calls.size} call; write one call as a tool step" }
        return GateRound.Called(calls.map(::call))
    }

    private fun call(step: JsonObject): GateCall {
        val unknown = step.keys - callKeys
        require(unknown.isEmpty()) { "a tool step holds only ${callKeys.joinToString()}, not ${unknown.sorted().joinToString()}: $step" }
        val tool = step.text("tool")
        require(tool in replayable) { "the dumper cannot replay a call to $tool; it replays ${replayable.sorted().joinToString()}" }
        val args = (step["args"] as? JsonObject) ?: JsonObject(emptyMap())
        if (tool == GUEST_READ && "response" !in step) return GateCall(tool, args, response = null)
        if (tool !in appAnswered) return GateCall(tool, args, step.text("response"))
        require("response" !in step) { "the app answers $tool itself, so its step holds no response: $step" }
        return GateCall(tool, args, response = null)
    }

    private fun JsonObject.text(field: String): String =
        requireNotNull(this[field]?.jsonPrimitive?.takeIf { it.isString }?.content) { "\"$field\" must be text" }
}
