package app.otto.car3d

import app.otto.garage.model3d.CAR_BIN
import app.otto.garage.model3d.CAR_JSON
import app.otto.garage.model3d.Car3dFile
import app.otto.garage.model3d.Car3dFolder
import app.otto.model.CarId
import app.otto.storage.copyOf
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random

const val SPLATS = 64

fun carBin(splats: Int = SPLATS, seed: Int = 1): ByteArray = Random(seed).nextBytes(splats * 16)

fun carJson(vararg ids: String = arrayOf("front-left", "hood", "windshield"), count: Int = SPLATS): String {
    val parts = ids.joinToString { """{"id": "$it", "name": "A part", "at": [1.9, 0.4, -0.8], "out": [0, 0, -1], "reach": 0.5, "seen": 5}""" }
    return """{"count": $count, "min": [-2.7, 0.0, -1.0], "max": [2.7, 1.7, 1.0], "scaleLog": [-9.2, 0.0], "parts": [$parts]}"""
}

fun zipOf(vararg files: Pair<String, ByteArray>): ByteArray = ByteArrayOutputStream().also { out ->
    ZipOutputStream(out).use { zip ->
        for ((name, bytes) in files) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(bytes)
        }
    }
}.toByteArray()

suspend fun Car3dFolder.importZip(car: CarId, zip: ByteArray = carZip()): Car3dFile = import(car) { into -> copyOf(into) { zip.inputStream() } }

fun carZip(json: String = carJson(), bin: ByteArray = carBin()): ByteArray = zipOf(CAR_JSON to json.toByteArray(), CAR_BIN to bin)
