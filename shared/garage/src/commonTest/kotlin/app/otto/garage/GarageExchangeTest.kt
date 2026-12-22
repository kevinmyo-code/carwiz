package app.otto.garage

import app.otto.model.CarId
import app.otto.sync.Arriving
import app.otto.sync.PartKey
import app.otto.sync.Parts
import app.otto.sync.PartsChange
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.test.runTest

private const val SEEDS = 300

class GarageExchangeTest {
    private suspend fun exchange(older: SyncedPhone, newer: SyncedPhone, agreed: Parts): Parts {
        val theirs = older.parts()
        newer.synced.update(Arriving(theirs, agreed::containsKey)) { kept -> becoming(settled(agreed, theirs, kept.parts, newer), kept.parts) }
        val both = newer.parts()
        older.synced.update(Arriving(both, agreed::containsKey)) { kept -> becoming(both, kept.parts) }
        return both
    }

    private fun becoming(wanted: Parts, here: Parts) = PartsChange(wanted.filter { (key, body) -> here[key] != body }, here.keys - wanted.keys) { null }

    private fun settled(agreed: Parts, theirs: Parts, mine: Parts, phone: SyncedPhone): Parts {
        fun one(key: PartKey) = when {
            theirs[key] == agreed[key] -> mine[key]
            mine[key] == agreed[key] -> theirs[key]
            key in agreed && (key !in theirs || key !in mine) -> null
            else -> phone.synced.merge(key, theirs.getValue(key), mine.getValue(key))
        }
        val all = (theirs.keys + mine.keys).mapNotNull { key -> one(key)?.let { key to it } }.toMap()
        return all.filterKeys { key -> phone.synced.ownerOf(key).let { it == null || it in all } }
    }

    @Test
    fun twoPhonesThatTradeTheirPartsEndTheSameAndLoseNoEdit() = runTest {
        repeat(SEEDS) { seed ->
            val random = Random(seed)
            val edits = RandomEdits(random)
            val phones = listOf(SyncedPhone(), SyncedPhone())
            var agreed: Parts = emptyMap()
            repeat(12) { round ->
                val where = "seed $seed round $round"
                val (older, newer) = phones.shuffled(random)
                val (onOlder, onNewer) = listOf(older, newer).map { phone ->
                    val before = CarFacts(phone.garage())
                    repeat(random.nextInt(8)) { phone.saved.update(edits::edit) }
                    EditsOfOnePhone(before, CarFacts(phone.garage()))
                }
                agreed = exchange(older, newer, agreed)
                assertEquals(older.parts(), newer.parts(), where)
                assertKept(onOlder, onNewer, older.garage(), newer.garage(), "$where on the older phone")
                assertKept(onNewer, onOlder, newer.garage(), older.garage(), "$where on the newer phone")
                assertToldByOnePhone(older.garage(), newer.garage(), where)
                phones.forEach { assertEquals(it.parts(), it.reopened().parts(), "$where after a restart") }
            }
        }
    }

    @Test
    fun partsAddedOnEitherPhoneAreOnBothAfterwards() = runTest {
        val (one, two) = List(2) { SyncedPhone() }
        val shared = bareCar.copy(vin = civicVin)
        one.holds(Garage(listOf(shared.copy(maintenance = MaintenanceLog(listOf(oilOnADay)), scans = listOf(fullScan)))))
        two.holds(Garage(listOf(shared.copy(id = CarId("two"), maintenance = MaintenanceLog(listOf(wipersAWhileAgo)), clears = listOf(clearThatCameBack)))))
        exchange(one, two, emptyMap())
        listOf(one, two).forEach { phone ->
            val car = phone.garage().cars.single()
            assertEquals(setOf(oilOnADay, wipersAWhileAgo), car.maintenance.entries.toSet())
            assertEquals(listOf(fullScan) to listOf(clearThatCameBack), car.scans to car.clears)
        }
        assertEquals(listOf(CarId("bare"), CarId("two")), listOf(one, two).map { it.garage().cars.single().id })
    }

    @Test
    fun aFixJudgedOnOnePhoneIsJudgedOnTheOther() = runTest {
        val fixed = openDiagnosis.copy(state = DiagnosisState.Fixed(oilFix))
        val car = bareCar.copy(diagnoses = listOf(fixed), maintenance = MaintenanceLog(listOf(wipersAWhileAgo)))
        val (one, two) = List(2) { SyncedPhone().holds(Garage(listOf(car))) }
        val agreed = one.parts()
        val clean = Scan(oilFix.at + 20.days, carScan())
        one.saved.update { (it.receive(clean, FilingTarget.UserPicked(car.id)) as Received.Saved).garage }
        exchange(two, one, agreed)
        assertEquals(DiagnosisState.Confirmed(oilFix, clean.at, FixProof.Scan), two.garage().cars.single().diagnoses.single().state)
        assertEquals(DiagnosisState.Confirmed(oilFix, clean.at, FixProof.Scan), one.garage().cars.single().diagnoses.single().state)
    }
}
