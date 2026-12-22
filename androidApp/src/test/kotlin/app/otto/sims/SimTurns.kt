package app.otto.sims

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import java.io.File
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal object SimTurns {
    private val turnKeys = setOf("user", "photo", "car_does", "expect", "interrupt_after_chars", "after_lookup", "scripted")
    private val stepKeys = setOf("for_s", "live", "adapter")
    private val expectKeys = setOf(
        "reply_matches", "reply_not_matches", "tool_called", "no_tool_call", "tool_call_count",
        "answers_match", "answers_not_match", "facts_match", "told_back", "covers",
    )
    private val sayKeys = setOf("say")
    private val callKeys = setOf("call", "args")

    fun turn(turn: JsonObject, folder: File): SimTurn {
        turn.only(turnKeys, "a turn")
        require(("user" in turn) != ("photo" in turn)) { "a turn holds the user's words in \"user\" or a photo path in \"photo\", not both" }
        val said = if ("user" in turn) SimSaid.Words(turn.text("user")) else SimSaid.Photo(photo(folder, turn.text("photo")))
        return SimTurn(
            said,
            turn["car_does"]?.jsonArray.orEmpty().map { step(it.jsonObject) },
            expect(turn["expect"]?.jsonObject ?: JsonObject(emptyMap())),
            turn["interrupt_after_chars"]?.let { turn.whole("interrupt_after_chars").also { chars -> require(chars >= 1) { "interrupt_after_chars is a whole number from 1" } } },
            turn.yes("after_lookup"),
            turn["scripted"]?.jsonArray?.map { round(it.jsonArray) },
        )
    }

    fun step(step: JsonObject): SimStep {
        step.only(stepKeys, "a car_does step")
        val seconds = step.whole("for_s").also { require(it >= 1) { "for_s is a whole number of seconds from 1" } }
        val plug = step["adapter"]?.let {
            val key = step.text("adapter")
            requireNotNull(SimPlug.entries.firstOrNull { plug -> plug.key == key }) { "a step's \"adapter\" is ${SimPlug.entries.joinToString { it.key }}, not $key" }
        }
        return SimStep(seconds, step["live"]?.jsonObject?.let(::liveValues).orEmpty(), plug)
    }

    private fun photo(folder: File, path: String): File =
        File(folder, path).canonicalFile.also { require(it.isFile) { "no photo at $path, from ${folder.path}" } }

    private fun expect(expect: JsonObject): TurnExpect {
        expect.only(expectKeys, "\"expect\"")
        return TurnExpect(
            expect.regexes("reply_matches"),
            expect.regexes("reply_not_matches"),
            expect["tool_called"]?.let { if (it is JsonArray) expect.texts("tool_called") else listOf(expect.text("tool_called")) }.orEmpty(),
            expect["no_tool_call"]?.jsonPrimitive?.booleanOrNull ?: false,
            expect["tool_call_count"]?.jsonObject?.mapValues { (_, count) -> requireNotNull(count.jsonPrimitive.intOrNull) { "a tool call count is a whole number" } }.orEmpty(),
            expect.regexes("answers_match"),
            expect.regexes("answers_not_match"),
            expect.regexes("facts_match"),
            expect["told_back"]?.let { expect.texts("told_back") },
            expect.texts("covers").map(SimFeatures::named).toSet(),
        )
    }

    private fun round(events: JsonArray): List<ModelEvent> {
        require(events.isNotEmpty()) { "a scripted round holds at least one say or call" }
        return events.map { event(it.jsonObject) } + ModelEvent.Finished(ModelFinish.Stop)
    }

    private fun event(event: JsonObject): ModelEvent = if ("say" in event) {
        event.only(sayKeys, "a scripted say")
        ModelEvent.Text(event.text("say"))
    } else {
        event.only(callKeys, "a scripted call")
        ModelEvent.ToolCall(event.text("call"), event["args"]?.jsonObject.orEmpty().mapValues { (_, value) -> value.jsonPrimitive.content })
    }
}
