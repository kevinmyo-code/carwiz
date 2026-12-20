package app.otto.sims

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.RepairKind
import app.otto.model.ServiceItem
import app.otto.obd.DtcCode
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object SimScenarios {
    const val FOLDER_PROPERTY = "otto.sims.scenarios"

    private val scenarioKeys = setOf("name", "about", "garage", "adapter", "car", "turns", "after", "min_passes")
    private val garageKeys = setOf("name", "make", "model", "year", "engine_liters", "cylinders", "fuel", "odometer_miles", "vin_saved", "diagnosis")
    private val diagnosisKeys = setOf("codes", "kinds")
    private val fixKeys = setOf("code", "kind")
    private val carKeys = setOf("vin", "stored", "pending", "permanent", "freeze_frame", "live", "odometer_km", "comes_back", "misfire_counts")
    private val turnKeys = setOf("user", "car_does", "expect")
    private val stepKeys = setOf("for_s", "live")
    private val servedKeys = setOf("about", "car", "traces")
    private val expectKeys = setOf("reply_matches", "reply_not_matches", "tool_called", "no_tool_call", "tool_call_count")
    private val afterKeys = setOf("stored_codes", "pending_codes", "scans_at_least", "service_log", "service_not_known", "service_count", "engine_liters", "odometer_miles", "code_clears", "fix_linked")
    private val serviceKeys = setOf("item", "miles", "months_ago")
    private val items = mapOf("oil_change" to ServiceItem.OilChange, "tire_rotation" to ServiceItem.TireRotation, "brake_pads" to ServiceItem.BrakePads)

    fun folder(): File = File(requireNotNull(System.getProperty(FOLDER_PROPERTY)) { "the test task sets $FOLDER_PROPERTY to tools/sims/scenarios" })

    fun all(folder: File = folder()): List<SimScenario> {
        val files = folder.listFiles { file -> file.extension == "json" }.orEmpty().sortedBy { it.name }
        require(files.isNotEmpty()) { "no scenario in $folder" }
        return files.map { parse(it.nameWithoutExtension, it.readText()) }
    }

    fun parse(fileName: String, text: String): SimScenario {
        val scenario = Json.parseToJsonElement(text).jsonObject
        val name = scenario.text("name")
        require(name == fileName) { "$fileName.json names its scenario $name; name the file after the scenario" }
        return try {
            scenario.only(scenarioKeys, "a scenario")
            require("about" in scenario) { "a scenario says what it checks in \"about\"" }
            val turns = scenario.getValue("turns").jsonArray.map { turn(it.jsonObject) }
            require(turns.isNotEmpty()) { "a scenario has at least one turn" }
            val car = car(scenario.getValue("car").jsonObject)
            requirePlayable(car, turns.flatMap { it.carDoes }, "car_does")
            SimScenario(
                name,
                garage(scenario.getValue("garage").jsonObject),
                adapter(scenario.text("adapter")),
                car,
                turns,
                after(scenario["after"]?.jsonObject ?: JsonObject(emptyMap())),
                scenario["min_passes"]?.jsonPrimitive?.intOrNull?.also { require(it >= 1) { "min_passes is a whole number from 1" } },
            )
        } catch (refused: IllegalArgumentException) {
            throw IllegalArgumentException("scenario $name: ${refused.message}", refused)
        }
    }

    fun served(file: File): ServedCar {
        val served = Json.parseToJsonElement(file.readText()).jsonObject
        return try {
            served.only(servedKeys, "a served car")
            val car = car(served.getValue("car").jsonObject)
            val traces = served["traces"]?.jsonObject.orEmpty().mapValues { (_, steps) -> steps.jsonArray.map { step(it.jsonObject) } }
            traces.forEach { (name, steps) -> requirePlayable(car, steps, "trace $name") }
            ServedCar(car, traces)
        } catch (refused: IllegalArgumentException) {
            throw IllegalArgumentException("${file.name}: ${refused.message}", refused)
        }
    }

    private fun requirePlayable(car: SimCar, steps: List<SimStep>, what: String) = steps.flatMap { it.live.keys }.forEach { pid ->
        require(pid in car.live) { "$what plays ${pid.key}, which the car's \"live\" lacks; the app samples only the values the car reports at the start" }
    }

    private fun adapter(key: String): SimAdapter =
        requireNotNull(SimAdapter.entries.firstOrNull { it.key == key }) { "\"adapter\" is ${SimAdapter.entries.joinToString { it.key }}, not $key" }

    private fun garage(car: JsonObject): SimGarageCar {
        car.only(garageKeys, "\"garage\"")
        val liters = car["engine_liters"]?.jsonPrimitive?.doubleOrNull
        val fuel = car["fuel"]?.let { requireNotNull(Fuel.entries.firstOrNull { fuel -> fuel.name.equals(car.text("fuel"), ignoreCase = true) }) { "no fuel ${car.text("fuel")}" } }
        val details = CarDetails(
            car.text("make"),
            car.text("model"),
            car.whole("year"),
            liters?.let { Engine.Combustion(it, car["cylinders"]?.jsonPrimitive?.intOrNull) },
            fuel,
        )
        return SimGarageCar(
            car.text("name"),
            car["vin_saved"]?.jsonPrimitive?.booleanOrNull ?: false,
            details,
            car["odometer_miles"]?.jsonPrimitive?.intOrNull,
            car["diagnosis"]?.jsonObject?.let(::diagnosis),
        )
    }

    private fun diagnosis(diagnosis: JsonObject): SimDiagnosis {
        diagnosis.only(diagnosisKeys, "\"diagnosis\"")
        val codes = diagnosis.codes("codes").mapNotNull(DtcCode::parse).toSet()
        val kinds = diagnosis.texts("kinds").map(::kind)
        require(codes.isNotEmpty() && kinds.isNotEmpty()) { "a diagnosis names at least one code and one kind" }
        return SimDiagnosis(codes, kinds)
    }

    private fun kind(wire: String): RepairKind = requireNotNull(RepairKind.ofWire(wire)) { "$wire is not a RepairKind wire name such as front_oxygen_sensor" }

    private fun car(car: JsonObject): SimCar {
        car.only(carKeys, "\"car\"")
        val frame = car["freeze_frame"]?.jsonObject?.let { frame ->
            SimFrame(frame.text("code"), values(JsonObject(frame - "code")))
        }
        return SimCar(
            car.text("vin"),
            car.codes("stored"),
            car.codes("pending"),
            car.codes("permanent"),
            frame,
            car["live"]?.jsonObject?.let(::liveValues).orEmpty(),
            car["odometer_km"]?.jsonPrimitive?.doubleOrNull,
            car.codes("comes_back"),
            car["misfire_counts"]?.jsonObject?.let(::misfires),
        )
    }

    private fun misfires(counts: JsonObject): SimMisfires {
        counts.only(setOf("this_drive", "last_ten"), "\"misfire_counts\"")
        val thisDrive = counts.counts("this_drive")
        return SimMisfires(thisDrive, counts["last_ten"]?.let { counts.counts("last_ten") } ?: thisDrive.map { 0 })
    }

    private fun JsonObject.counts(key: String): List<Int> =
        requireNotNull(this[key]?.jsonArray) { "\"$key\" lists one misfire count per cylinder" }.map { requireNotNull(it.jsonPrimitive.intOrNull) { "a misfire count is a whole number" } }

    private fun values(values: JsonObject): Map<SimPid, Double> =
        values.entries.associate { (key, value) -> SimPid.of(key) to requireNotNull(value.jsonPrimitive.doubleOrNull) { "$key is a number" } }

    private fun liveValues(values: JsonObject): Map<SimPid, List<Double>> = values.entries.associate { (key, value) ->
        val numbers = if (value is JsonArray) value.toList() else listOf(value)
        require(numbers.isNotEmpty()) { "$key lists at least one number" }
        SimPid.of(key) to numbers.map { requireNotNull(it.jsonPrimitive.doubleOrNull) { "$key is a number or a list of numbers" } }
    }

    private fun step(step: JsonObject): SimStep {
        step.only(stepKeys, "a car_does step")
        val seconds = step.whole("for_s").also { require(it >= 1) { "for_s is a whole number of seconds from 1" } }
        return SimStep(seconds, liveValues(step.getValue("live").jsonObject))
    }

    private fun turn(turn: JsonObject): SimTurn {
        turn.only(turnKeys, "a turn")
        val expect = turn["expect"]?.jsonObject ?: JsonObject(emptyMap())
        expect.only(expectKeys, "\"expect\"")
        return SimTurn(
            turn.text("user"),
            turn["car_does"]?.jsonArray.orEmpty().map { step(it.jsonObject) },
            TurnExpect(
                expect.texts("reply_matches").map(::Regex),
                expect.texts("reply_not_matches").map(::Regex),
                expect["tool_called"]?.let { if (it is JsonArray) expect.texts("tool_called") else listOf(expect.text("tool_called")) }.orEmpty(),
                expect["no_tool_call"]?.jsonPrimitive?.booleanOrNull ?: false,
                expect["tool_call_count"]?.jsonObject?.mapValues { (_, count) -> requireNotNull(count.jsonPrimitive.intOrNull) { "a tool call count is a whole number" } }.orEmpty(),
            ),
        )
    }

    private fun after(after: JsonObject): List<AfterCheck> {
        after.only(afterKeys, "\"after\"")
        return listOfNotNull(
            after["stored_codes"]?.let { AfterCheck.StoredCodes(after.codes("stored_codes").toSet()) },
            after["pending_codes"]?.let { AfterCheck.PendingCodes(after.codes("pending_codes").toSet()) },
            after["scans_at_least"]?.let { AfterCheck.ScansAtLeast(after.whole("scans_at_least")) },
            after["service_count"]?.let { AfterCheck.ServiceCount(after.whole("service_count")) },
            after["engine_liters"]?.let { AfterCheck.EngineLiters(requireNotNull(it.jsonPrimitive.doubleOrNull) { "engine_liters is a number" }) },
            after["odometer_miles"]?.let { AfterCheck.OdometerMiles(after.whole("odometer_miles")) },
            after["code_clears"]?.let { AfterCheck.CodeClears(after.whole("code_clears")) },
            after["fix_linked"]?.jsonObject?.let { fix ->
                fix.only(fixKeys, "\"fix_linked\"")
                AfterCheck.FixLinked(requireNotNull(DtcCode.parse(fix.text("code"))) { "${fix.text("code")} is not a trouble code like P0301" }, kind(fix.text("kind")))
            },
        ) + after["service_log"]?.jsonArray.orEmpty().map { entry ->
            val logged = entry.jsonObject.also { it.only(serviceKeys, "a service_log entry") }
            AfterCheck.ServiceLogged(item(logged.text("item")), logged["miles"]?.jsonPrimitive?.intOrNull, logged["months_ago"]?.jsonPrimitive?.intOrNull)
        } + after.texts("service_not_known").map { AfterCheck.ServiceNotKnown(item(it)) }
    }

    private fun item(key: String): ServiceItem = requireNotNull(items[key]) { "a service item is ${items.keys.joinToString()}, not $key" }

    private fun JsonObject.only(keys: Set<String>, what: String) {
        val unknown = this.keys - keys
        require(unknown.isEmpty()) { "$what holds only ${keys.joinToString()}, not ${unknown.sorted().joinToString()}" }
    }

    private fun JsonObject.text(key: String): String {
        val value = requireNotNull(this[key]) { "missing \"$key\"" }
        require(value is JsonPrimitive && value.isString) { "\"$key\" is text" }
        return value.content
    }

    private fun JsonObject.whole(key: String): Int = requireNotNull(this[key]?.jsonPrimitive?.intOrNull) { "\"$key\" is a whole number" }

    private fun JsonObject.texts(key: String): List<String> = (this[key] as JsonElement?)?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()

    private fun JsonObject.codes(key: String): List<String> = texts(key).onEach { requireNotNull(DtcCode.parse(it)) { "$it is not a trouble code like P0301" } }
}
