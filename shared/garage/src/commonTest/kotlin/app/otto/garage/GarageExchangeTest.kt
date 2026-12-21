package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.sync.Arriving
import app.otto.sync.PartKey
import app.otto.sync.Parts
import app.otto.sync.PartsChange
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

private class Driver(private val random: Random) {
    private var now = at(1_700_000_000)
    private var carsAdded = 0

    private fun later(): Instant = (now + random.nextInt(1, 30 * 86_400).let { it * 1_000_003L }.microseconds).also { now = it }

    private fun entry() = ServiceEntry(
        if (random.nextBoolean()) ServiceWork.Listed(ServiceItem.entries.random(random)) else ServiceWork.Described.of("Work ${random.nextInt(3)}")!!,
        DoneWhen.About(random.nextInt(3), if (random.nextBoolean()) at(1_700_000_000) else later()),
        Miles(random.nextInt(2)),
        EntrySource.App,
    )

    fun edit(garage: Garage): Garage {
        val car = garage.cars.randomOrNull(random)
        if (car == null || random.nextInt(12) == 0) return garage.withNewCar()
        val code = dtc("P0${random.nextInt(170, 173)}")
        return when (random.nextInt(14)) {
            0 -> garage.delete(car.id)
            1 -> garage.rename(car.id, "Name ${random.nextInt(9)}")
            2 -> garage.tell(car.id, CarDetails.None.copy(year = random.nextInt(2000, 2005), fuel = Fuel.entries.random(random).takeIf { random.nextBoolean() }))
            3 -> garage.notKnown(car.id, setOf(CriticalDetail.entries.random(random)), later())
            4 -> garage.readOdometer(car.id, OdometerReading(Miles(random.nextInt(200_000)), later(), OdometerSource.entries.random(random)))
            5, 6 -> garage.logService(car.id, entry())
            7 -> car.maintenance.entries.randomOrNull(random)?.let { garage.deleteService(car.id, 0, it) } ?: garage
            8 -> car.maintenance.entries.randomOrNull(random)?.let { garage.editService(car.id, 0, it, entry()) } ?: garage
            9 -> garage.setIntervals(car.id, mapOf(ServiceItem.entries.random(random) to ServiceInterval.of(Miles(random.nextInt(200, 300)), null)!!))
                .quickCheckOffered(car.id, later())
            10 -> (garage.receive(Scan(later(), carScan(stored = codes(code.value), odometer = kilometres(random.nextDouble(1.0, 200_000.0)))), FilingTarget.UserPicked(car.id)) as Received.Saved).garage
            11 -> garage.cleared(car.id, CodeClear(later(), listOf(code), ClearEnd.Cleared, null)).introduce()
            12 -> garage.diagnosed(car.id, later(), setOf(code), listOf(RepairKind.entries.random(random)))
            else -> car.maintenance.entries.lastOrNull()?.let { garage.fixed(car.id, code, Fix(it, RepairKind.VacuumLeak)) } ?: garage
        }
    }

    private fun Garage.withNewCar(): Garage {
        val vin = listOf(corollaVin, civicVin, null).random(random).takeIf { vin -> cars.none { it.vin == vin } }
        return add(CarId("car-${carsAdded++}"), "New ${random.nextInt(9)}", vin)
    }
}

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
    fun twoPhonesThatTradeTheirPartsEndTheSame() = runTest {
        repeat(150) { seed ->
            val random = Random(seed)
            val driver = Driver(random)
            val phones = listOf(SyncedPhone(), SyncedPhone())
            var agreed: Parts = emptyMap()
            repeat(12) { round ->
                phones.forEach { phone -> repeat(random.nextInt(8)) { phone.saved.update(driver::edit) } }
                val (older, newer) = phones.shuffled(random)
                agreed = exchange(older, newer, agreed)
                assertEquals(older.parts(), newer.parts(), "seed $seed round $round")
                phones.forEach { assertEquals(it.parts(), it.reopened().parts(), "seed $seed round $round after a restart") }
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
        assertEquals(DiagnosisState.Confirmed(oilFix, clean.at, OutcomeCopy.Withheld), two.garage().cars.single().diagnoses.single().state)
        assertEquals(DiagnosisState.Confirmed(oilFix, clean.at, OutcomeCopy.Undecided), one.garage().cars.single().diagnoses.single().state)
    }
}
