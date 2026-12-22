package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.sync.Arriving
import app.otto.sync.KeptParts
import app.otto.sync.PartKey
import app.otto.sync.PartsChange
import app.otto.sync.StoreName
import app.otto.sync.SyncMarks
import app.otto.sync.SyncedStore
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement

class SyncedGarage(private val saved: SavedGarage, private val log: DebugLog, private val carGone: suspend (CarId) -> Unit) : SyncedStore {
    private val telling = Mutex()
    private val untold = MutableStateFlow<Set<CarId>>(emptySet())

    override val name = StoreName.Garage

    override val edits: Flow<Unit> = saved.garage.filterNotNull().map { }

    override fun ownerOf(key: PartKey): PartKey? = key.owningCar()

    override fun merge(key: PartKey, older: JsonElement, newer: JsonElement): JsonElement? = mergedPart(key, older, newer)

    override suspend fun read(): KeptParts? = kept()?.let { KeptParts(it.garage.parts(), it.marks) }

    override suspend fun update(arriving: Arriving, change: (KeptParts) -> PartsChange?): Boolean {
        kept() ?: return false
        val written = saved.sync { before ->
            before.changed(arriving, change)?.also { after -> untold.update { it + before.garage.carIds() - after.garage.carIds() } }
        }
        if (written) tellGoneCars()
        return written
    }

    override suspend fun remark(change: (SyncMarks?) -> SyncMarks?): Boolean {
        kept() ?: return false
        return saved.sync { before -> change(before.marks)?.let { before.copy(marks = it) } }
    }

    private suspend fun kept(): KeptGarage? = try {
        saved.kept()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "the garage was not read for sync: ${e::class.simpleName} ${e.message}")
        null
    }

    private suspend fun tellGoneCars() = telling.withLock {
        untold.value.forEach { car ->
            if (saved.garage.value?.car(car) == null) tellGone(car)
            untold.update { it - car }
        }
    }

    private suspend fun tellGone(car: CarId) = try {
        carGone(car)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "what the phone kept of a car that sync removed was not all forgotten: ${e::class.simpleName} ${e.message}")
    }
}

private fun KeptGarage.changed(arriving: Arriving, change: (KeptParts) -> PartsChange?): KeptGarage? {
    val joined = garage.joining(arriving)
    val asked = change(KeptParts(joined.parts(), marks)) ?: return null
    val placed = joined.removing(asked.remove).placing(asked.put)
    return KeptGarage(placed.underOwnRules(), asked.marks(placed.parts()))
}

private fun Garage.carIds(): Set<CarId> = cars.map { it.id }.toSet()
