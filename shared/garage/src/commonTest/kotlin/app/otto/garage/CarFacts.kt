package app.otto.garage

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.OdometerReading
import app.otto.model.known
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private typealias Facts = Map<String, Any>

private fun SavedCar.facts(): Facts = buildMap {
    vin?.let { put("vin", it) }
    if (name != UNNAMED_CAR) put("name", CarPiece.Named(name, nameByOtto))
    putAll(told.facts())
    notKnown.forEach { (detail, at) -> put("not known $detail", at.toEpochMilliseconds()) }
    odometers.told?.let { put("odometer told", it.fact()) }
    odometers.car?.let { put("odometer read", it.fact() to odometers.conflictConfirmed) }
    maintenance.intervals.forEach { (item, interval) -> put("interval $item", interval) }
    maintenance.notKnown.forEach { (item, at) -> put("service not known $item", at.toEpochMilliseconds()) }
    maintenance.offeredAt?.let { put("quick check", it.toEpochMilliseconds()) }
    maintenance.entries.groupingBy(::entryText).eachCount().forEach { (entry, count) -> put("entry $entry", count) }
    scans.forEach { put("scan ${it.at.toEpochMilliseconds()}", it.reads) }
    clears.forEach { put("clear ${it.at.toEpochMilliseconds()}", it.before to it.end) }
    buildSheet?.let { put("build sheet", BuildSheetRecord.of(it)) }
    diagnoses.forEach { put("diagnosis ${it.call.toEpochMilliseconds()}", it.fact()) }
}

private fun CarDetails.facts(): Facts =
    listOf("make" to make, "model" to model, "year" to year, "engine" to engine, "fuel" to fuel, "build" to build.takeIf { it != Build.None })
        .mapNotNull { (name, value) -> value?.let { "told $name" to it } }
        .toMap()

private fun OdometerReading.fact() = miles to at.toEpochMilliseconds()

private fun Diagnosis.fact() = DiagnosisRecord.of(copy(upload = OutcomeCopy.KeptOnPhone))

internal class CarFacts private constructor(private val ofCars: Map<CarId, Facts>, private val accountIds: Map<CarId, AccountCarId>) {
    constructor(garage: Garage) : this(garage.cars.associate { it.id to it.facts() }, garage.cars.associate { it.id to it.accountId })

    fun of(car: CarId): Facts = ofCars[car].orEmpty()

    fun holds(car: AccountCarId): Boolean = car in accountIds.values

    fun carsHere(): Map<CarId, AccountCarId> = accountIds
}

internal class EditsOfOnePhone(private val agreed: CarFacts, private val edited: CarFacts) {
    fun changesTo(car: CarId?): Map<String, Any?> {
        val before = car?.let(agreed::of).orEmpty()
        val after = car?.let(edited::of).orEmpty()
        return (before.keys + after.keys).filter { before[it] != after[it] }.associateWith { after[it] }
    }

    fun cars(): Map<CarId, AccountCarId> = edited.carsHere()

    fun deleted(car: AccountCarId): Boolean = agreed.holds(car) && !edited.holds(car)
}

internal fun assertKept(mine: EditsOfOnePhone, theirs: EditsOfOnePhone, here: Garage, there: Garage, where: String) {
    for ((id, account) in mine.cars()) {
        if (theirs.deleted(account)) continue
        val car = assertNotNull(here.car(id), "$where: car ${id.value} is gone and no one deleted it")
        val myChanges = mine.changesTo(id)
        val theirChanges = theirs.changesTo(there.carSyncedAs(car.accountId))
        val facts = car.facts()
        (myChanges - theirChanges.keys).forEach { (fact, value) ->
            if (value == null || !(car.answers(fact, value) || car.replaced(value))) assertEquals(value, facts[fact], "$where: ${id.value} $fact")
        }
        val myName = myChanges["name"] as? CarPiece.Named
        val theirName = theirChanges["name"] as? CarPiece.Named
        if (myName?.byOtto == false && theirName?.byOtto == true) assertEquals<Any?>(myName, facts["name"], "$where: ${id.value} typed name")
    }
}

private fun SavedCar.answers(fact: String, saidAt: Any): Boolean {
    if (fact == "odometer read" && odometers.conflict == null) return saidAt == (odometers.car?.fact() to true)
    if (maintenance.entries.any { fact == "service not known ${it.listedItem}" }) return true
    val detail = CriticalDetail.entries.firstOrNull { fact == "not known $it" } ?: return false
    return detail in told.known() || (detail == CriticalDetail.Odometer && odometers.newest?.let { it.at.toEpochMilliseconds() >= saidAt as Long } == true)
}

private fun SavedCar.replaced(saved: Any): Boolean {
    if ((saved as? BuildSheetRecord)?.sheet()?.fits(vin) == false) return true
    val was = (saved as? DiagnosisRecord)?.diagnosis() ?: return false
    return was.state == DiagnosisState.Open && diagnoses.any { it.codes == was.codes && it.symptom == was.symptom && it.call > was.call }
}

internal fun assertToldByOnePhone(here: Garage, there: Garage, where: String) = here.cars.forEach { car ->
    val twin = there.carSyncedAs(car.accountId)?.let(there::car)
    car.diagnoses.forEach { diagnosis ->
        val sameThere = twin?.diagnoses?.find { it.call.savedAs(diagnosis.call) }
        assertTrue(sameThere == null || OutcomeCopy.FromOtherPhone in listOf(diagnosis.upload, sameThere.upload), "$where: both phones tell the server about ${diagnosis.call}")
    }
}
