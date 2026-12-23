package app.otto.garage.model3d

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import okio.Path

const val CAR_JSON = "car.json"
const val CAR_BIN = "car.bin"
private const val BYTES_A_SPLAT = 16L

class Car3dModel(val json: Path, val bin: Path, val spots: Set<CarSpot>)

fun spotsIn(carJson: String, binBytes: Long): Set<CarSpot>? = try {
    val car = Json.parseToJsonElement(carJson).jsonObject
    val count = car.field("count").jsonPrimitive.long
    require(binBytes > 0 && binBytes % BYTES_A_SPLAT == 0L && count == binBytes / BYTES_A_SPLAT) { "car.bin does not hold $count splats" }
    listOf("min", "max").forEach { car.field(it).requireNumbers(3) }
    car.field("scaleLog").requireNumbers(2)
    val spots = car.field("parts").jsonArray.map { spotIn(it.jsonObject) }
    spots.toSet().also { require(it.size == spots.size) { "a part is there twice" } }
} catch (_: IllegalArgumentException) {
    null
}

private fun spotIn(part: JsonObject): CarSpot {
    listOf("at", "out").forEach { part.field(it).requireNumbers(3) }
    require(part.field("reach").jsonPrimitive.double > 0) { "a part has no reach" }
    val id = part.field("id").jsonPrimitive.content
    return requireNotNull(CarSpot.of(id)) { "no part is named $id" }
}

private fun JsonObject.field(name: String): JsonElement = requireNotNull(this[name]) { "$name is missing" }

private fun JsonElement.requireNumbers(count: Int) {
    val numbers = jsonArray.map { it.jsonPrimitive.double }
    require(numbers.size == count && numbers.all(Double::isFinite)) { "expected $count numbers, got $numbers" }
}
