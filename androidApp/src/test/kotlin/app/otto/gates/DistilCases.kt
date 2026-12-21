package app.otto.gates

import app.otto.model.CarId
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.model.TroubleCodeFormat
import app.otto.voice.CallDiagnosis
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.RepairCase
import app.otto.voice.TranscriptLine.Who
import java.io.File
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class DistilCase(val name: String, val call: PastCall, val profile: List<ProfileChoice>, val diagnoses: List<RepairCase>)

object DistilCases {
    const val FOLDER_PROPERTY = "otto.distils.cases"

    private val caseKeys = setOf("name", "about", "car", "known_profile", "diagnoses", "lines", "expect", "min_passes")

    private val started = Instant.parse("2026-12-15T17:00:00Z")

    private val repairKeys = setOf("number", "kind", "worked")

    private val garageCar = CarId("distil-case-car")

    fun all(): List<DistilCase> {
        val folder = File(requireNotNull(System.getProperty(FOLDER_PROPERTY)) { "run it with ./gradlew :androidApp:dumpDistils" })
        val files = folder.listFiles { file -> file.extension == "json" }.orEmpty().sortedBy { it.name }
        require(files.isNotEmpty()) { "no distil case in $folder" }
        return files.map { parse(it.nameWithoutExtension, it.readText()) }
    }

    fun parse(fileName: String, text: String): DistilCase {
        val case = Json.parseToJsonElement(text).jsonObject
        val name = case.text("name")
        require(name == fileName) { "$fileName.json names its case $name; name the file after the case" }
        return try {
            val unknown = case.keys - caseKeys
            require(unknown.isEmpty()) { "a distil case holds only ${caseKeys.joinToString()}, not ${unknown.sorted().joinToString()}" }
            val expect = requireNotNull(case["expect"] as? JsonObject) { "\"expect\" must be an object" }
            checkExpectedProfile(expect)
            checkExpectedDiagnosis(expect)
            val diagnoses = (case["diagnoses"] as? JsonArray).orEmpty().map { diagnosed(it.jsonObject) }
            checkExpectedRepairs(expect, diagnoses)
            DistilCase(name, call(case), choices(case["known_profile"] as? JsonObject ?: JsonObject(emptyMap())), diagnoses)
        } catch (refused: IllegalArgumentException) {
            throw IllegalArgumentException("distil case $name: ${refused.message}", refused)
        }
    }

    private fun call(case: JsonObject): PastCall {
        val car = case["car"]?.takeIf { it != JsonNull }?.let { case.text("car") }
        val lines = requireNotNull(case["lines"] as? JsonArray) { "\"lines\" must be a list of user and otto lines" }.mapIndexed { index, element ->
            val line = element.jsonObject
            val who = when (line.keys.singleOrNull()) {
                "user" -> Who.User
                "otto" -> Who.Otto
                else -> throw IllegalArgumentException("a line holds one of user or otto: $line")
            }
            PastLine.Said(who, line.text(line.keys.single()), (index * 10).seconds)
        }
        require(lines.any { it.who == Who.User }) { "the call needs at least one user line" }
        return PastCall(started, car, 3.minutes, lines, garageCar = if (car == null) PastCallCar.NoCar else PastCallCar.Own(garageCar))
    }

    private fun choices(fields: JsonObject): List<ProfileChoice> = fields.map { (slot, value) ->
        requireNotNull(ProfileChoice.of(slot, value.jsonPrimitive.content)) { "$slot: ${value.jsonPrimitive.content} is not a profile choice; the choices are ${ProfileChoice.entries.joinToString { "${it.slot.wire}: ${it.wire}" }}" }
    }

    private fun diagnosed(fields: JsonObject): RepairCase {
        val symptom = fields["symptom"]?.let { symptom(fields.text("symptom")) }
        val repair = fields["repair"]?.let { kind(fields.text("repair")) }
        return RepairCase(started - 14.days, CallDiagnosis(fields.texts("codes"), fields.texts("kinds").map(::kind), symptom), repair)
    }

    private fun checkExpectedRepairs(expect: JsonObject, diagnoses: List<RepairCase>) {
        val repairs = (expect["repairs"] as? JsonArray).orEmpty().map { it.jsonObject }
        repairs.forEach { repair ->
            require(repair.keys == repairKeys) { "a repair holds ${repairKeys.joinToString()}, not ${repair.keys.joinToString()}" }
            require(repair.getValue("number").jsonPrimitive.int in 1..diagnoses.size) { "a repair names one of the ${diagnoses.size} diagnoses by its number" }
            requireNotNull(RepairWorked.ofWire(repair.text("worked"))) { "\"worked\" is one of ${RepairWorked.entries.joinToString { it.wire }}" }
            kind(repair.text("kind"))
        }
    }

    private fun kind(wire: String): RepairKind = requireNotNull(RepairKind.ofWire(wire)) { "$wire is not a repair kind; the kinds are ${RepairKind.entries.joinToString { it.wire }}" }

    private fun symptom(wire: String): Symptom = requireNotNull(Symptom.ofWire(wire)) { "$wire is not a symptom; the symptoms are ${Symptom.entries.joinToString { it.wire }}" }

    private fun checkExpectedProfile(expect: JsonObject) {
        val set = choices(expect["profile"] as? JsonObject ?: JsonObject(emptyMap())).map { it.slot.wire }
        val absent = (expect["profile_absent"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }
        val slots = ProfileSlot.entries.map { it.wire }
        require(slots.containsAll(absent)) { "\"profile_absent\" lists slots from ${slots.joinToString()}, not ${(absent - slots.toSet()).joinToString()}" }
        require(set.intersect(absent.toSet()).isEmpty()) { "a slot is in both \"profile\" and \"profile_absent\"" }
    }

    private fun checkExpectedDiagnosis(expect: JsonObject) {
        val codes = expect.texts("diagnosis_codes")
        val kinds = expect.texts("diagnosis_first_kinds").map(::kind)
        expect["diagnosis_symptom"]?.let { symptom(expect.text("diagnosis_symptom")) }
        require(codes.isEmpty() || "diagnosis_symptom" !in expect) { "a case expects \"diagnosis_codes\" or a \"diagnosis_symptom\", not both" }
        require(codes.all(TroubleCodeFormat::matches)) { "\"diagnosis_codes\" lists trouble codes such as P0171, not ${codes.filterNot(TroubleCodeFormat::matches).joinToString()}" }
        require(kinds.size <= CallDiagnosis.MOST_KINDS) { "\"diagnosis_first_kinds\" lists at most ${CallDiagnosis.MOST_KINDS} kinds" }
    }

    private fun JsonObject.texts(field: String): List<String> = (this[field] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }

    private fun JsonObject.text(field: String): String =
        requireNotNull(this[field]?.jsonPrimitive?.takeIf { it.isString }?.content) { "\"$field\" must be text" }
}
