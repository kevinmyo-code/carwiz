package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.sync.Arriving
import app.otto.sync.PartKey
import app.otto.sync.Parts
import app.otto.sync.PartsChange
import app.otto.sync.SyncMarks
import kotlin.test.assertNotNull
import kotlinx.serialization.json.Json

val someMarks = SyncMarks(account = "user-1", keyId = "key-1", build = "build-1", head = 7, seen = mapOf("record-1" to "digest-1"))

class SyncedPhone(val file: MemoryFile = MemoryFile(), writes: TextFile = file, carGone: suspend (CarId) -> Unit = {}) {
    val lines = mutableListOf<String>()
    val gone = mutableListOf<CarId>()
    val kept = KeptCopies()
    private val log = DebugLog { _, message -> lines += message }
    val saved = SavedGarage(GarageStore(writes, kept, log), log)
    val synced = SyncedGarage(saved, log) { car ->
        gone += car
        carGone(car)
    }

    suspend fun garage(): Garage = saved.load()

    suspend fun parts(): Parts = assertNotNull(synced.read()).parts

    suspend fun marks(): SyncMarks? = assertNotNull(synced.read()).marks

    suspend fun holds(garage: Garage): SyncedPhone = apply { saved.update { garage } }

    suspend fun take(put: Parts = emptyMap(), remove: Set<PartKey> = emptySet(), marks: SyncMarks? = someMarks, arriving: Arriving = Arriving.Nothing): Boolean =
        synced.update(arriving) { PartsChange(put, remove) { marks } } != null

    suspend fun reopened() = SyncedPhone(file)
}

fun carKey(car: String, vararg names: String) = PartKey(listOf("car", car) + names)

fun parts(vararg texts: Pair<PartKey, String>): Parts = texts.associate { (key, text) -> key to Json.parseToJsonElement(text) }
