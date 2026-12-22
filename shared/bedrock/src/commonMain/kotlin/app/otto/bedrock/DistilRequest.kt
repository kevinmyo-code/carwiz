package app.otto.bedrock

import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.voice.CallDiagnosis
import app.otto.voice.IssueState
import app.otto.voice.MemoryGate
import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.Remembered
import app.otto.voice.RepairBudget
import app.otto.voice.RepairCase
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.kind
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object DistilRequest {
    const val TRANSCRIPT_CHARS = 16_000
    private const val MAX_OUTPUT_TOKENS = 800
    private const val PHOTO = "[sent a photo]"

    val INSTRUCTIONS = """
        You read one phone call between a driver and Otto, a voice mechanic for their car. You decide what Otto should remember for the driver's next calls.
        Keep only car topics: symptoms, warning lights, repairs, maintenance, how and where the driver uses the car, and their plans for the car. Leave out everything else, such as health, family, work, money, and opinions.
        Never keep a name, a phone number, an email or street address, a VIN, a plate, or an adapter address in a change or in the note. Call the driver "the user" there, never by name: a name goes only in "${DistilAnswer.USER_NAME}". Never learn the name, or that the user gave one.
        Keep only what the user said. Otto's lines are context. Never keep something only Otto said.
        Answer with the ${DistilAnswer.TOOL} tool. "note" is one line on what the call was about. "changes" holds at most ${MemoryGate.MOST_CHANGES} changes, each one of these:
        - "learn" a new memory, with "kind" user for a fact about the driver, car for a fact about this car, or issue for an open problem with this car, and "text".
        - "replace" a known memory, with its "id" and the new "text", when the user corrected or updated it.
        - "mentioned" a known memory, with its "id", when the user raised it again with nothing new.
        - "resolve" an open issue, with its "id", when the user says it is fixed or gone.
        When you learn or replace an issue, "${DistilAnswer.ASK}" is the question a friend who is a mechanic would open the next call with: one short, warm question of at most 12 words about what the user planned to do or how the problem is now, such as "Did you get that thermostat sorted?" or "Is it still shaking on the highway?" It must make sense on its own two weeks later. Put no name, date, weekday, or trouble code in it, and never say that something is fixed.
        "${DistilAnswer.USER_NAME}" is only for when Otto asked what to call the user and the user answered, or when the user asked Otto to call them something: the name as they want to be called. Set "${DistilAnswer.NAME_DECLINED}" to true instead when they would rather not give a name. Leave both out otherwise.
        "${DistilAnswer.PROFILE}" holds how the driver deals with their car: ${ProfileSlot.entries.joinToString(", ") { it.wire }}. The choices: ${ProfileChoice.entries.joinToString("; ") { "${it.slot.wire} ${it.wire}, ${it.words}" }}. A brake job or any part the user replaced is ${ProfileChoice.DoesRepairs.wire}. Set a field when the user said it in this call, in any words, such as "I do my own brakes", "I always take it to the shop", "I work at a dealer", "just give me the short version", or "I don't have tools". Never set one from a guess: a question, such as how to change the oil, or weighing a choice the user has not made, sets nothing. Leave out a field the known profile already holds, unless the user changed it. A changed field goes in "${DistilAnswer.PROFILE}", never in "changes".
        "${ProfileSlot.RepairBudget.wire}" is roughly the most the user wants to spend on one repair, as a whole number in their own currency, such as 500 for "I try to keep repairs under about 500 bucks". "${ProfileSlot.PreferredShop.wire}" is the repair shop the user said they trust or always use, with its "${DistilAnswer.SHOP_NAME}" and, only if they said it, its "${DistilAnswer.SHOP_PLACE}": a town or a street. A shop's name and place are the only name and place you may keep, and only there. A budget goes only in the profile.
        "${DistilAnswer.DIAGNOSIS}" is only for a call where Otto discussed a trouble code, such as P0171, or a problem with no code, such as an oil leak or squealing brakes, and named or ranked its likely causes. Unlike the changes, it comes from Otto's lines. "${DistilAnswer.DIAGNOSIS_CODES}" holds the codes discussed. Only when there is no code, set "${DistilAnswer.DIAGNOSIS_SYMPTOM}" instead, to one of: ${Symptom.entries.joinToString(", ") { it.wire }}. "${DistilAnswer.DIAGNOSIS_KINDS}" holds the kinds of repair Otto named, in his order, most likely first, at most ${CallDiagnosis.MOST_KINDS}, from: ${RepairKind.entries.joinToString(", ") { it.wire }}. Use other for a cause none of them fits. Leave "${DistilAnswer.DIAGNOSIS}" out otherwise.
        Each text is one short sentence of at most ${MemoryGate.MOST_CHARS} characters, and so is the note. Never learn what a known memory already says, or the car's year, make, or model, which the app already has. A call with no car in the garage learns only user facts. With nothing worth keeping, send no changes.
    """.trimIndent()

    private val REPAIRS_ASKED = """
        Answer "${DistilAnswer.REPAIRS}" first, once for every diagnosis under "Diagnoses not settled", by its "${DistilAnswer.REPAIR_NUMBER}". "${DistilAnswer.REPAIR_WORKED}" is what the user said in this call about a repair of that problem:
        - "${RepairWorked.Yes.wire}" when it was repaired and the problem is gone, such as "it's been running smooth since".
        - "${RepairWorked.No.wire}" when it was repaired and the problem is still there.
        - "${RepairWorked.NotSure.wire}" when it was repaired and the user cannot tell yet or did not say how it went, such as "I've barely driven it".
        - "${DistilAnswer.NO_NEWS}" when the user said nothing about a repair of it, or only plans one, such as "I'm going to replace it".
        Except with "${DistilAnswer.NO_NEWS}", give the "${DistilAnswer.REPAIR_KIND}" of repair that was done. When Otto asks if the repair done fixed it, the user's answer is about that repair. Take the answer only from what the user said, never from a cause or a repair only Otto named. Resolving or mentioning a memory in "changes" does not replace this answer.
    """.trimIndent()

    fun body(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>, cases: List<RepairCase>): JsonObject = buildJsonObject {
        putJsonArray("system") { addJsonObject { put("text", INSTRUCTIONS) } }
        putJsonArray("messages") {
            addJsonObject {
                put("role", "user")
                putJsonArray("content") { addJsonObject { put("text", asked(call, known, profile, cases)) } }
            }
        }
        putJsonObject("toolConfig") {
            putJsonArray("tools") {
                addJsonObject {
                    putJsonObject("toolSpec") {
                        put("name", DistilAnswer.TOOL)
                        put("description", DistilAnswer.TOOL_DESCRIPTION)
                        putJsonObject("inputSchema") { put("json", DistilAnswer.schema(asksRepairs = cases.isNotEmpty())) }
                    }
                }
            }
            putJsonObject("toolChoice") { putJsonObject("tool") { put("name", DistilAnswer.TOOL) } }
        }
        putJsonObject("inferenceConfig") { put("maxTokens", MAX_OUTPUT_TOKENS) }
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

    private fun asked(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>, cases: List<RepairCase>): String = listOfNotNull(
        "Car: ${call.car?.takeIf { call.carId != null } ?: "none in the garage"}",
        "Known memories:\n${known.joinToString("\n") { known(it) }.ifEmpty { "none" }}",
        "Known profile:\n${profile.joinToString("\n") { "- ${it.slot.wire}: ${held(it)}" }.ifEmpty { "none" }}",
        "Diagnoses not settled:\n${cases.withIndex().joinToString("\n") { (at, case) -> listed(at + 1, case) }.ifEmpty { "none" }}",
        "The call:\n${transcript(call.lines)}",
        REPAIRS_ASKED.takeIf { cases.isNotEmpty() },
    ).joinToString("\n\n")

    private fun listed(number: Int, case: RepairCase): String {
        val problem = case.diagnosis.symptom?.said ?: case.diagnosis.codes.joinToString(" and ")
        return "$number. $problem, likely ${case.diagnosis.kinds.joinToString(", ") { it.wire }}. Repair done: ${case.repair?.wire ?: "none yet"}"
    }

    private fun held(answer: ProfileAnswer): String = when (answer) {
        is ProfileChoice -> answer.wire
        is RepairBudget -> answer.amount.toString()
        is PreferredShop -> listOfNotNull(answer.name, answer.place).joinToString(", ")
    }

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
}
