package app.otto.graph

import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.Diagnosis
import app.otto.garage.FixFor
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.cleared
import app.otto.garage.deleteService
import app.otto.garage.diagnosed
import app.otto.garage.editService
import app.otto.garage.fixedBy
import app.otto.garage.logService
import app.otto.garage.ottosTake
import app.otto.garage.repairAnswered
import app.otto.garage.repairAsked
import app.otto.garage.serviceNotKnown
import app.otto.garage.setIntervals
import app.otto.model.AnsweredBy
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.DriverAnswer
import app.otto.model.EntryDetails
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class GarageAsOnOnePhoneTest {
    @Test
    fun twoPhonesHoldWhatOnePhoneWould() = repeat(HISTORIES) { seed -> runTest { play(seed) } }

    private suspend fun TestScope.play(seed: Int) {
        val random = Random(seed)
        val cloud = Cloud()
        val phones = List(2) { SyncedPhone(this, cloud) }
        val before = random.beforeTheFirstSync()
        phones.first().change(before)
        phones.forEach { it.signIn() }
        sync(phones)
        var alone = before(Garage())
        val history = mutableListOf("history $seed")
        val changed = phones.map { mutableSetOf<String>() }
        repeat(random.nextInt(3, 9)) { number ->
            if (random.nextInt(4) == 0) {
                sync(phones)
                changed.forEach { it.clear() }
                history += "both sync"
                return@repeat
            }
            val phone = random.nextInt(phones.size)
            val step = random.step(phones[phone].gti(), number) ?: return@repeat
            if (step.clashesWith.any { it in changed[1 - phone] }) return@repeat
            phones[phone].change(step.edit)
            alone = step.edit(alone)
            changed[phone] += step.touches
            history += "phone $phone ${step.name}"
        }
        sync(phones)
        val expected = facts(checkNotNull(alone.car(gti)))
        phones.forEachIndexed { phone, synced -> assertEquals(expected, facts(synced.gti()), "phone $phone after $history") }
    }

    private suspend fun SyncedPhone.gti(): SavedCar = checkNotNull(garage().car(gti))

    private fun TestScope.sync(phones: List<SyncedPhone>) = repeat(3) {
        phones.forEach { it.opensTheApp() }
        aWhilePasses()
        phones.forEach { it.appShown.value = false }
        runCurrent()
    }

    private fun facts(car: SavedCar): Map<String, Any?> = mapOf(
        "entries" to car.maintenance.entries.groupingBy { it }.eachCount(),
        "services not known" to car.maintenance.notKnown,
        "intervals" to ServiceItem.entries.associateWith(car.maintenance::interval),
        "told" to car.told,
        "not known" to car.notKnown,
        "odometers" to car.odometers,
        "scans" to car.scans.map { it.at },
        "clears" to car.clears.map { it.at }.sorted(),
        "diagnoses" to car.withoutOwnMarks().diagnoses.map { it.call to it.state },
        "Otto's take" to car.ottosTake(now, emptyList()),
    )

    private class Step(val name: String, val touches: Set<String> = emptySet(), val clashesWith: Set<String> = touches, val edit: (Garage) -> Garage)

    private fun Random.beforeTheFirstSync(): (Garage) -> Garage {
        val repaired = codes.filter { nextBoolean() }
        val cleared = nextInt(3) > 0
        return { garage ->
            repaired.foldIndexed(garage.add(gti, "GTI")) { index, held, code ->
                val repair = oilChange.copy(done = DoneWhen.On(LocalDate(2026, 10, 1 + index)), mileage = Miles(59_000 + index))
                held.diagnosed(gti, now - (100 - index).days, setOf(code), listOf(RepairKind.VacuumLeak)).logService(gti, repair).fixedBy(gti, repair, FixFor(code, RepairKind.VacuumLeak), now, TimeZone.UTC)
            }.let { if (cleared) it.cleared(gti, CodeClear(now - 25.days, codes, ClearEnd.Cleared, null)) else it }
        }
    }

    private fun Random.step(car: SavedCar, number: Int): Step? {
        val at = now - (200 - number).hours
        val code = codes.random(this)
        val item = listOf(ServiceItem.OilChange, ServiceItem.TireRotation).random(this)
        val entry = car.maintenance.entries.randomOrNull(this)
        return when (nextInt(17)) {
            0, 1 -> logs(ServiceEntry(ServiceWork.Listed(item), DoneWhen.On(LocalDate(2026, 9, 1 + number)), Miles(60_000 + number), EntrySource.App))
            2 -> entry?.let { corrects(it, if (nextBoolean()) it.copy(details = EntryDetails(cost = Money.ofCents(100L * (number + 1)))) else it.copy(mileage = Miles(65_000 + number))) }
            3 -> entry?.let { was -> Step("deletes $was", setOf("not known ${was.listedItem}", ENTRIES), clashesWith = setOf("not known ${was.listedItem}", ENTRIES, SCANS)) { it.deleteService(gti, was) } }
            4 -> Step("hears a diagnosis of $code", setOf("diagnosis $code")) { it.diagnosed(gti, at, setOf(code), listOf(RepairKind.VacuumLeak)) }
            5 -> entry?.let { by -> Step("fixes $code by $by", setOf("diagnosis $code", ENTRIES), clashesWith = setOf("diagnosis $code", ENTRIES, SCANS)) { it.fixedBy(gti, by, FixFor(code, RepairKind.VacuumLeak), now, TimeZone.UTC) } }
            6, 7 -> scans(at, listOf(emptyList(), listOf(code)).random(this), finished = nextBoolean())
            8 -> Step("clears $code at $at", setOf(CLEARS), clashesWith = setOf(SCANS)) { it.cleared(gti, CodeClear(at, listOf(code), ClearEnd.Cleared, null)) }
            9 -> sets(item, if (nextBoolean()) ServiceIntervals.of(item) else checkNotNull(ServiceInterval.of(Miles(7_000 + 100 * number), 11)))
            10 -> Step("tells the year ${2000 + number}", setOf("year")) { it.tell(gti, CarDetails.None.copy(year = 2000 + number)) }
            11 -> Step("does not know the odometer at $at") { it.notKnown(gti, setOf(CriticalDetail.Odometer), at) }
            12 -> reads(OdometerReading(Miles(70_000 + number), at, listOf(OdometerSource.Car, OdometerSource.Told).random(this)))
            13 -> car.diagnoses.randomOrNull(this)?.let { asks(it, at) }
            14, 15 -> car.diagnoses.randomOrNull(this)?.let { answers(it, DriverAnswer(RepairWorked.entries.random(this), at, AnsweredBy.Tap)) }
            else -> Step("does not know $item at $at", setOf("not known $item")) { it.serviceNotKnown(gti, item, at) }
        }
    }

    private fun logs(entry: ServiceEntry) = Step("logs $entry") { it.logService(gti, entry) }

    private fun corrects(was: ServiceEntry, now: ServiceEntry) = Step("corrects $was to $now", setOf(ENTRIES), clashesWith = setOf(ENTRIES, SCANS)) { it.editService(gti, was, now) }

    private fun scans(at: Instant, found: List<DtcCode>, finished: Boolean): Step {
        val monitors = if (finished) mapOf(Monitor.Catalyst to MonitorState.Complete) else emptyMap()
        return Step("scans $found at $at, finished $finished", setOf(SCANS), clashesWith = codes.map { "diagnosis $it" }.toSet() + CLEARS + ENTRIES) { it.scanned(gti, at, found, monitors) }
    }

    private fun asks(diagnosis: Diagnosis, at: Instant) = Step("asks about ${diagnosis.call} at $at", diagnosis.touched()) { it.repairAsked(gti, diagnosis.call, at) }

    private fun answers(diagnosis: Diagnosis, answer: DriverAnswer) =
        Step("answers $answer about ${diagnosis.call}", diagnosis.touched(), clashesWith = diagnosis.touched() + SCANS) { it.repairAnswered(gti, diagnosis.call, diagnosis.kinds.first(), answer) }

    private fun Diagnosis.touched() = setOf("diagnosis ${codes.single()}", ENTRIES)

    private fun sets(item: ServiceItem, interval: ServiceInterval) = Step("sets $item to $interval", setOf("interval $item")) { it.setIntervals(gti, mapOf(item to interval)) }

    private fun reads(reading: OdometerReading) = Step("reads $reading") { it.readOdometer(gti, reading) }

    private companion object {
        const val HISTORIES = 200
        const val SCANS = "scans"
        const val CLEARS = "clears"
        const val ENTRIES = "entries"
        val codes = listOf("P0171", "P0420").map { checkNotNull(DtcCode.parse(it)) }
    }
}
