package app.otto.car3d

import app.otto.garage.model3d.CarSpot
import app.otto.garage.model3d.ReadyCar
import app.otto.garage.model3d.readyCars
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ReadyCarFilesTest {
    private val folder = File("src/main/assets/car3d/cars")

    private val ReadyCar.scene: JsonObject
        get() {
            val bytes = ByteBuffer.wrap(File(folder, file).readBytes()).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(GLTF, bytes.getInt(0), "$file is not a binary glTF")
            val json = bytes.array().decodeToString(JSON_AT, JSON_AT + bytes.getInt(JSON_LENGTH_AT))
            return Json.parseToJsonElement(json).jsonObject
        }

    private fun JsonObject.names(of: String): Set<String> = getValue(of).jsonArray.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.content }.toSet()

    @Test
    fun theFolderHoldsOneFileForEachCar() {
        assertEquals(readyCars.map(ReadyCar::file).toSet(), folder.list().orEmpty().toSet())
    }

    @Test
    fun everyCarHasAllThePartsAUserCanTapAndPaintToColor() {
        for (car in readyCars) {
            val scene = car.scene
            val parts = scene.names("nodes").map { it.substringBefore("|") }.toSet()
            assertEquals(emptySet(), CarSpot.entries.map(CarSpot::id).toSet() - parts, car.id)
            assertTrue("paint" in scene.names("materials"), car.id)
        }
    }

    @Test
    fun everyCarIsSmallEnoughToShipInTheApp() {
        assertEquals(emptyList(), readyCars.filter { File(folder, it.file).length() > MOST_BYTES }.map(ReadyCar::id))
    }

    private companion object {
        const val GLTF = 0x46546C67
        const val JSON_LENGTH_AT = 12
        const val JSON_AT = 20
        const val MOST_BYTES = 1_500_000
    }
}
