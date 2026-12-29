package app.otto.voice

import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.model.newestFirst

internal object CarCards {
    private val MOVES_THE_CALL = setOf(OttoTool.UseAnotherCar, OttoTool.UseGarageCar, OttoTool.ManageCar, OttoTool.ConnectAdapter)

    fun changed(tool: OttoTool?, before: CarOnCall, after: CarOnCall, units: Units): CallCard? = when (tool) {
        OttoTool.LogService, OttoTool.EditService, OttoTool.DeleteService -> logChanged(before, after, units)
        OttoTool.SetServiceInterval -> intervalChanged(before, after, units)
        OttoTool.SaveCarDetails -> ofCar(after.car, units).takeIf { detailsChanged(before.car, after.car) }
        in MOVES_THE_CALL -> ofCar(after.car, units).takeIf { before.owner != after.owner || scan(before.car) != scan(after.car) || detailsChanged(before.car, after.car) }
        else -> null
    }.takeIf { fits(tool, before, after) }

    fun fits(tool: OttoTool?, before: CarOnCall, after: CarOnCall): Boolean = before.owner == after.owner || tool in MOVES_THE_CALL

    private fun logChanged(before: CarOnCall, after: CarOnCall, units: Units): CallCard? {
        val logged = after.car.ownSetup?.log ?: return null
        val had = before.car.ownSetup?.log.orEmpty()
        return if (logged == had) null else logbook(after.car, units, logged - had.toSet())
    }

    private fun intervalChanged(before: CarOnCall, after: CarOnCall, units: Units): CallCard? {
        val had = before.car.ownSetup?.intervals.orEmpty()
        val moved = after.car.ownSetup?.intervals.orEmpty().filter { (item, interval) -> had[item] != interval }.keys
        return if (moved.isEmpty()) null else upcoming(after.car, units, moved)
    }

    private fun detailsChanged(before: CarSnapshot, after: CarSnapshot): Boolean = before.details != after.details || before.miles != after.miles

    fun found(result: SetupResult): List<CallCard> {
        val asking = result as? SetupResult.NeedsName ?: return emptyList()
        val car = asking.found?.let { it.built ?: it.likely } ?: return emptyList()
        return listOf(CallCard.Facts(FactTopic.CarFound, car, listOfNotNull(asking.codes?.let(::codesLine))))
    }

    fun logbook(car: CarSnapshot, units: Units, lit: Collection<ServiceEntry> = emptyList()): CallCard? {
        val log = car.ownSetup?.log ?: return null
        val (first, rest) = log.newestFirst().partition { it in lit }
        return CallCard.ServiceHistory(first + rest, units, first.size)
    }

    fun upcoming(car: CarSnapshot, units: Units, lit: Set<ServiceItem> = emptySet()): CallCard? {
        val due = car.ownSetup?.due?.takeIf { it.isNotEmpty() } ?: return null
        val (first, rest) = due.partition { it.item in lit }
        return CallCard.Upcoming(first + rest, units, first.size)
    }

    fun ofCar(car: CarSnapshot, units: Units): CallCard? {
        val title = car.details.spoken ?: car.name.takeUnless { car is CarSnapshot.Guest } ?: return null
        val lines = listOfNotNull(
            car.details.engine?.let { CardLine.Fact("Engine", titled(SavedDetailWords.engineWords(it))) },
            car.details.fuel?.let { CardLine.Fact("Fuel", titled(CarSetupFacts.fuelWords.getValue(it))) },
            car.miles?.let { CardLine.Fact("Odometer", SaidDistance(units.distance.fromMiles(it), units.distance).spoken) },
            codesRead(car)?.let { codesLine(it, notRead(car)) },
        )
        return CallCard.Facts(FactTopic.Car, title, lines)
    }

    private fun codesLine(codes: List<CarCode>, notRead: List<String> = emptyList()) =
        CardLine.Fact("Trouble codes", codes.joinToString { it.code }.ifEmpty { if (ScanPart.missesCodes(notRead)) "Not fully read" else "None" })

    private fun codesRead(car: CarSnapshot): List<CarCode>? = when (car) {
        is CarSnapshot.Scanned -> car.codes
        is CarSnapshot.Guest -> car.guest.scan?.codes
        CarSnapshot.NoCar, is CarSnapshot.NotScanned -> null
    }

    private fun notRead(car: CarSnapshot): List<String> = when (car) {
        is CarSnapshot.Scanned -> car.notRead
        is CarSnapshot.Guest -> car.guest.scan?.notRead.orEmpty()
        CarSnapshot.NoCar, is CarSnapshot.NotScanned -> emptyList()
    }

    private fun scan(car: CarSnapshot) = when (car) {
        is CarSnapshot.Scanned -> car.at
        is CarSnapshot.Guest -> car.guest.scan?.at
        CarSnapshot.NoCar, is CarSnapshot.NotScanned -> null
    }

    private val CarSnapshot.miles: Miles? get() = ownSetup?.odometer?.readings?.current?.miles
}

internal fun titled(words: String): String = words.replaceFirstChar { it.titlecase() }
