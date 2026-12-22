package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.DriverAnswer
import app.otto.model.Engine
import app.otto.model.EntrySource
import app.otto.model.FactoryOption
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.PrintedSheet
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Symptom
import app.otto.obd.CarScan
import app.otto.obd.OutsideAir
import kotlin.random.Random
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Instant

internal class RandomEdits(private val random: Random) {
    private var now = at(1_700_000_000)
    private var carsAdded = 0

    private val edits: List<(Garage, SavedCar) -> Garage> = listOf(
        { garage, car -> if (random.nextInt(3) == 0) garage.delete(car.id) else garage },
        { garage, car -> garage.rename(car.id, listOf("Name ${random.nextInt(9)}", "Honda", UNNAMED_CAR).random(random)) },
        { garage, car -> garage.hears(car, told = detail()) },
        { garage, car -> garage.hears(car, told = detail()) },
        { garage, car -> garage.hears(car, notKnown = CriticalDetail.entries.random(random)) },
        { garage, car -> garage.hears(car, notKnown = CriticalDetail.Odometer) },
        { garage, car -> garage.decodesTheVinOf(car) },
        { garage, car -> garage.readsTheVinOf(car) },
        { garage, car -> garage.readOdometer(car.id, OdometerReading(Miles(random.nextInt(200_000)), later(), listOf(OdometerSource.Car, OdometerSource.Told).random(random))) },
        { garage, car -> garage.logService(car.id, entry()) },
        { garage, car -> garage.logService(car.id, car.maintenance.entries.randomOrNull(random) ?: entry()) },
        { garage, car -> car.maintenance.entries.randomOrNull(random)?.let { garage.deleteService(car.id, it) } ?: garage },
        { garage, car -> car.maintenance.entries.randomOrNull(random)?.let { garage.editService(car.id, it, entry()) } ?: garage },
        { garage, car -> ServiceItem.entries.random(random).let { garage.setIntervals(car.id, mapOf(it to interval(it))) } },
        { garage, car -> garage.serviceNotKnown(car.id, ServiceItem.entries.random(random), later()) },
        { garage, car -> garage.quickCheckOffered(car.id, later()) },
        { garage, car -> garage.scans(car, carScan(stored = codes(code().value), odometer = kilometres(random.nextDouble(1.0, 200_000.0))).copy(outside = outside())) },
        { garage, car -> garage.cleared(car.id, CodeClear(later(), listOf(code()), ClearEnd.Cleared, null)) },
        { garage, _ -> garage.introduce() },
        { garage, car -> garage.saveBuildSheet(car.id, sheet(), later()).first },
        { garage, car -> garage.removeBuildSheet(car.id) },
        { garage, car -> garage.diagnosed(car.id, later(), setOf(code()), listOf(RepairKind.entries.random(random))) },
        { garage, car -> garage.diagnosed(car.id, later(), emptySet(), listOf(RepairKind.entries.random(random)), Symptom.entries.random(random)) },
        { garage, car -> car.maintenance.entries.lastOrNull()?.let { garage.fixed(car.id, code(), Fix(FixSource.Logged(it), RepairKind.VacuumLeak)) } ?: garage },
        { garage, car -> car.diagnoses.randomOrNull(random)?.let { garage.repairAsked(car.id, it.call, later()) } ?: garage },
        { garage, car -> car.diagnoses.randomOrNull(random)?.let { garage.repairAnswered(car.id, it.call, it.kinds.first(), answer()) } ?: garage },
    )

    fun edit(garage: Garage): Garage {
        val car = garage.cars.randomOrNull(random)
        return if (car == null || random.nextInt(14) == 0) garage.withNewCar() else edits.random(random)(garage, car)
    }

    private fun later(): Instant = (now + random.nextInt(1, 30 * 86_400).let { it * 1_000_003L }.microseconds).also { now = it }

    private fun sheet() = PrintedSheet(
        listOf("Sunroof", "Tow package", "Heated seats").shuffled(random).take(2).mapNotNull { FactoryOption.of(null, it) },
        listOf(corollaVin, civicVin, null).random(random),
    )

    private fun code() = dtc("P0${random.nextInt(170, 173)}")

    private fun outside() = OutsideAir(random.nextInt(-30, 40).toDouble(), 101.0).takeIf { random.nextBoolean() }

    private fun answer() = DriverAnswer(RepairWorked.entries.random(random), later(), AnsweredBy.entries.random(random))

    private fun detail(): CarDetails = when (CriticalDetail.entries.random(random)) {
        CriticalDetail.Make -> CarDetails.None.copy(make = listOf("Honda", "Toyota").random(random))
        CriticalDetail.Model -> CarDetails.None.copy(model = listOf("Civic", "Corolla").random(random))
        CriticalDetail.Year -> CarDetails.None.copy(year = random.nextInt(2000, 2005))
        CriticalDetail.Engine -> CarDetails.None.copy(engine = Engine.Combustion(listOf(1.5, 2.0).random(random), listOf(3, 4, null).random(random)))
        CriticalDetail.Fuel -> CarDetails.None.copy(fuel = Fuel.entries.random(random))
        CriticalDetail.Odometer -> CarDetails.None.copy(build = Build(trim = listOf("EX", "LX", null).random(random), series = "10th"))
    }

    private fun Garage.hears(car: SavedCar, told: CarDetails = CarDetails.None, notKnown: CriticalDetail? = null): Garage =
        copy(selected = SelectedCar.Own(car.id)).hear(told, null, setOfNotNull(notKnown), later(), CarId("never"))

    private fun Garage.decodesTheVinOf(car: SavedCar): Garage {
        val vin = car.vin ?: return this
        return decoded(car.id, vin, VinDecode.Decoded(CarDetails("HONDA", listOf("Civic", "Accord").random(random), 2016, null, null), emptySet()))
    }

    private fun Garage.readsTheVinOf(car: SavedCar): Garage {
        val vin = listOf(corollaVin, civicVin).random(random).takeIf { carWith(it) == null && car.vin == null } ?: return this
        return scans(car, carScan(vin))
    }

    private fun Garage.scans(car: SavedCar, reads: CarScan): Garage =
        (receive(Scan(later(), reads), FilingTarget.UserPicked(car.id)) as Received.Saved).garage

    private fun interval(item: ServiceItem): ServiceInterval =
        if (random.nextInt(3) == 0) ServiceIntervals.of(item) else ServiceInterval.of(Miles(random.nextInt(200, 300)), null)!!

    private fun entry() = ServiceEntry(
        if (random.nextBoolean()) ServiceWork.Listed(ServiceItem.entries.random(random)) else ServiceWork.Described.of("Work ${random.nextInt(3)}")!!,
        DoneWhen.About(random.nextInt(3), if (random.nextBoolean()) at(1_700_000_000) else later()),
        Miles(random.nextInt(2)),
        EntrySource.App,
    )

    private fun Garage.withNewCar(): Garage {
        val vin = listOf(corollaVin, civicVin, null).random(random).takeIf { vin -> cars.none { it.vin == vin } }
        return add(CarId("car-${carsAdded++}"), "New ${random.nextInt(9)}", vin)
    }
}
