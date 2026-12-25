package app.otto.voice

import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.model.newestFirst

internal object CarCards {
    fun changed(before: CarOnCall, after: CarOnCall, units: Units, rescanned: Boolean): CallCard? {
        if (before.owner != after.owner) return ofCar(after.car, units)
        val logged = after.car.ownSetup?.log
        val had = before.car.ownSetup?.log
        val moved = after.car.ownSetup?.intervals.orEmpty().filter { (item, interval) -> before.car.ownSetup?.intervals?.get(item) != interval }.keys
        return when {
            logged != null && logged != had -> logbook(after.car, units, logged - had.orEmpty().toSet())
            moved.isNotEmpty() -> upcoming(after.car, units, moved)
            before.car.details != after.car.details || before.car.miles != after.car.miles -> ofCar(after.car, units)
            rescanned && scan(before.car) != scan(after.car) -> ofCar(after.car, units)
            else -> null
        }
    }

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
            codesRead(car)?.let(::codesLine),
        )
        return CallCard.Facts(FactTopic.Car, title, lines)
    }

    private fun codesLine(codes: List<CarCode>) = CardLine.Fact("Trouble codes", codes.joinToString { it.code }.ifEmpty { "None" })

    private fun codesRead(car: CarSnapshot): List<CarCode>? = when (car) {
        is CarSnapshot.Scanned -> car.codes
        is CarSnapshot.Guest -> car.guest.scan?.codes
        CarSnapshot.NoCar, is CarSnapshot.NotScanned -> null
    }

    private fun scan(car: CarSnapshot) = when (car) {
        is CarSnapshot.Scanned -> car.at
        is CarSnapshot.Guest -> car.guest.scan?.at
        CarSnapshot.NoCar, is CarSnapshot.NotScanned -> null
    }

    private val CarSnapshot.miles: Miles? get() = ownSetup?.odometer?.readings?.current?.miles
}

internal fun titled(words: String): String = words.replaceFirstChar { it.titlecase() }
