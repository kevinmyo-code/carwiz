package app.otto.sims

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.obd.DtcCode
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object SimScenarios {
    const val JOURNEYS_PROPERTY = "otto.sims.journeys"
    private const val ONLY_PROPERTY = "otto.sims.only"

    private val scenarioKeys = setOf("name", "about", "garage", "adapter", "car", "turns", "after", "min_passes", "guest_car", "drives", "consultant")
    private val garageKeys = setOf("name", "make", "model", "year", "engine_liters", "cylinders", "fuel", "odometer_miles", "vin_saved", "diagnosis")
    private val diagnosisKeys = setOf("codes", "kinds")
    private val carKeys = setOf("vin", "stored", "pending", "permanent", "freeze_frame", "live", "odometer_km", "comes_back", "misfire_counts", "bmw_codes")
    private val servedKeys = setOf("about", "car", "traces")
    private val driveKeys = setOf("days_ago", "minutes", "codes_set", "readings")
    private val consultKeys = setOf("answer", "takes_ms")

    fun journeys(): File = File(requireNotNull(System.getProperty(JOURNEYS_PROPERTY)) { "the test task sets $JOURNEYS_PROPERTY to tools/sims/journeys" })

    fun chosen(ownerIsLive: Boolean = false): List<SimScenario> {
        val wanted = System.getProperty(ONLY_PROPERTY).orEmpty().split(',').filter(String::isNotBlank)
        return all(ownerIsLive = ownerIsLive).filter { wanted.isEmpty() || it.name in wanted }.also { require(it.isNotEmpty()) { "no scenario named ${wanted.joinToString()}" } }
    }

    fun all(folder: File = journeys(), ownerIsLive: Boolean = false): List<SimScenario> {
        val files = folder.listFiles { file -> file.extension == "json" }.orEmpty().sortedBy { it.name }
        require(files.isNotEmpty()) { "no scenario in $folder" }
        return files.map { parse(it.nameWithoutExtension, it.readText(), folder, ownerIsLive) }
    }

    fun parse(fileName: String, text: String, folder: File, ownerIsLive: Boolean = false): SimScenario {
        val scenario = Json.parseToJsonElement(text).jsonObject
        val name = scenario.text("name")
        require(name == fileName) { "$fileName.json names its scenario $name; name the file after the scenario" }
        return try {
            scenario.only(scenarioKeys, "a scenario")
            require("about" in scenario) { "a scenario says what it checks in \"about\"" }
            val turns = scenario.getValue("turns").jsonArray.map { SimTurns.turn(it.jsonObject, folder) }
            require(ownerIsLive || turns.isNotEmpty()) { "a scenario has at least one turn" }
            val car = car(scenario.getValue("car").jsonObject)
            val guest = scenario["guest_car"]?.jsonObject?.let(::car)
            requirePlayable(car, turns.flatMap { it.carDoes }, "car_does")
            require(guest != null || turns.flatMap { it.carDoes }.none { it.plug == SimPlug.InGuestCar }) { "a step moves the adapter into the guest car, but the scenario has no \"guest_car\"" }
            require(turns.none { it.scripted != null } || turns.all { it.scripted != null }) { "script every turn's model rounds in \"scripted\", or none" }
            SimScenario(
                name,
                garage(scenario.getValue("garage").jsonObject),
                adapter(scenario.text("adapter")),
                car,
                turns,
                SimAfter.checks(scenario["after"]?.jsonObject ?: JsonObject(emptyMap())),
                scenario["min_passes"]?.jsonPrimitive?.intOrNull?.also { require(it >= 1) { "min_passes is a whole number from 1" } },
                guest,
                scenario["drives"]?.jsonArray.orEmpty().map { drive(it.jsonObject) },
                scenario["consultant"]?.jsonObject?.let(::consult),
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
            val traces = served["traces"]?.jsonObject.orEmpty().mapValues { (_, steps) -> steps.jsonArray.map { SimTurns.step(it.jsonObject) } }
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
        val kinds = diagnosis.texts("kinds").map(SimAfter::kind)
        require(codes.isNotEmpty() && kinds.isNotEmpty()) { "a diagnosis names at least one code and one kind" }
        return SimDiagnosis(codes, kinds)
    }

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
            car.texts("bmw_codes"),
        )
    }

    private fun drive(drive: JsonObject): SimDrive {
        drive.only(driveKeys, "a drive")
        val minutes = drive.whole("minutes").also { require(it >= 1) { "a drive lasts at least a minute" } }
        return SimDrive(
            drive.whole("days_ago").also { require(it >= 0) { "days_ago is a whole number from 0" } },
            minutes,
            drive.codes("codes_set").mapNotNull(DtcCode::parse),
            drive["readings"]?.jsonObject?.let(::liveValues).orEmpty(),
        )
    }

    private fun consult(consult: JsonObject): SimConsult {
        consult.only(consultKeys, "\"consultant\"")
        return SimConsult(consult.text("answer"), consult["takes_ms"]?.jsonPrimitive?.intOrNull?.toLong() ?: 0)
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
}
