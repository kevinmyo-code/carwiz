package app.otto.gemini

import app.otto.voice.IssueState
import app.otto.voice.MemoryGate
import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.Remembered
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.kind
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object GeminiDistilRequest {
    const val TRANSCRIPT_CHARS = 16_000
    private const val MAX_OUTPUT_TOKENS = 800
    private const val THINKING_LEVEL = "minimal"
    private const val PHOTO = "[sent a photo]"

    val INSTRUCTIONS = """
        You read one phone call between a driver and Otto, a voice mechanic for their car. You decide what Otto should remember for the driver's next calls.
        Keep only car topics: symptoms, warning lights, repairs, maintenance, how and where the driver uses the car, and their plans for the car. Leave out everything else, such as health, family, work, money, and opinions.
        Never keep a name, a phone number, an email or street address, a VIN, a plate, or an adapter address in a change or in the note.
        Keep only what the user said. Otto's lines are context. Never keep something only Otto said.
        Answer with JSON. "note" is one line on what the call was about. "changes" holds at most ${MemoryGate.MOST_CHANGES} changes, each one of these:
        - "learn" a new memory, with "kind" user for a fact about the driver, car for a fact about this car, or issue for an open problem with this car, and "text".
        - "replace" a known memory, with its "id" and the new "text", when the user corrected or updated it.
        - "mentioned" a known memory, with its "id", when the user raised it again with nothing new.
        - "resolve" an open issue, with its "id", when the user says it is fixed or gone.
        "${GeminiDistilAnswer.USER_NAME}" is only for when Otto asked what to call the user and the user answered, or when the user asked Otto to call them something: the name as they want to be called. Set "${GeminiDistilAnswer.NAME_DECLINED}" to true instead when they would rather not give a name. Leave both out otherwise.
        "${GeminiDistilAnswer.PROFILE}" holds how the driver deals with their car: ${ProfileSlot.entries.joinToString(", ") { it.wire }}. Set a field only when the user said it plainly in this call, such as "I do my own brakes", "just give me the short version", or "I don't have tools". Never set one from a guess. Leave out a field the known profile already holds, unless the user changed it.
        Each text is one short sentence of at most ${MemoryGate.MOST_CHARS} characters, and so is the note. Never learn what a known memory already says. A call with no car in the garage learns only user facts. With nothing worth keeping, send no changes.
    """.trimIndent()

    fun body(call: PastCall, known: List<Remembered>, profile: List<ProfileChoice>): JsonObject = buildJsonObject {
        putJsonObject("systemInstruction") { putJsonArray("parts") { addJsonObject { put("text", INSTRUCTIONS) } } }
        putJsonArray("contents") {
            addJsonObject {
                put("role", "user")
                putJsonArray("parts") { addJsonObject { put("text", asked(call, known, profile)) } }
            }
        }
        putJsonObject("generationConfig") {
            put("maxOutputTokens", MAX_OUTPUT_TOKENS)
            putJsonObject("thinkingConfig") { put("thinkingLevel", THINKING_LEVEL) }
            put("responseMimeType", "application/json")
            putJsonObject("responseSchema") { answerSchema() }
        }
    }

    fun transcript(lines: List<PastLine>): String {
        val all = lines.map { line -> line.who to "${speaker(line.who)}: ${said(line)}" }
        val dropOrder = all.indices.filter { all[it].first == Who.Otto } + all.indices.filter { all[it].first == Who.User }
        val dropped = mutableSetOf<Int>()
        var length = all.sumOf { it.second.length + 1 } - 1
        for (index in dropOrder) {
            if (length <= TRANSCRIPT_CHARS) break
            dropped += index
            length -= all[index].second.length + 1
        }
        return all.filterIndexed { index, _ -> index !in dropped }.joinToString("\n") { it.second }
    }

    private fun asked(call: PastCall, known: List<Remembered>, profile: List<ProfileChoice>): String = listOf(
        "Car: ${call.car?.takeIf { call.carId != null } ?: "none in the garage"}",
        "Known memories:\n${known.joinToString("\n") { known(it) }.ifEmpty { "none" }}",
        "Known profile:\n${profile.joinToString("\n") { "- ${it.slot.wire}: ${it.wire}" }.ifEmpty { "none" }}",
        "The call:\n${transcript(call.lines)}",
    ).joinToString("\n\n")

    private fun known(memory: Remembered): String {
        val resolved = (memory as? Remembered.OpenIssue)?.state is IssueState.Resolved
        return "- id ${memory.id.value}, ${memory.kind.wire}${if (resolved) ", resolved" else ""}: ${memory.text}"
    }

    private fun speaker(who: Who): String = when (who) {
        Who.User -> "User"
        Who.Otto -> "Otto"
    }

    private fun said(line: PastLine): String = when (line) {
        is PastLine.Said -> line.text
        is PastLine.PhotoSent -> PHOTO
    }

    private fun JsonObjectBuilder.answerSchema() {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("note") { put("type", "string") }
            putJsonObject(GeminiDistilAnswer.USER_NAME) { put("type", "string") }
            putJsonObject(GeminiDistilAnswer.NAME_DECLINED) { put("type", "boolean") }
            putJsonObject(GeminiDistilAnswer.PROFILE) {
                put("type", "object")
                putJsonObject("properties") {
                    ProfileSlot.entries.forEach { slot -> putJsonObject(slot.wire) { oneOf(ProfileChoice.entries.filter { it.slot == slot }.map { it.wire }) } }
                }
            }
            putJsonObject("changes") {
                put("type", "array")
                putJsonObject("items") {
                    put("type", "object")
                    putJsonObject("properties") {
                        putJsonObject("action") { oneOf(GeminiDistilAnswer.ACTIONS) }
                        putJsonObject("kind") { oneOf(GeminiDistilAnswer.KINDS) }
                        putJsonObject("id") { put("type", "string") }
                        putJsonObject("text") { put("type", "string") }
                    }
                    putJsonArray("required") { add("action") }
                }
            }
        }
        putJsonArray("required") {
            add("note")
            add("changes")
        }
    }

    private fun JsonObjectBuilder.oneOf(values: Collection<String>) {
        put("type", "string")
        putJsonArray("enum") { values.forEach { add(it) } }
    }
}
