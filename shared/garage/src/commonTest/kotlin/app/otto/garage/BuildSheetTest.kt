package app.otto.garage

import app.otto.model.CarId
import app.otto.model.FactoryOption
import app.otto.model.PrintedSheet
import app.otto.model.printedSheet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class BuildSheetTest {
    private val civic = CarId("civic")
    private val jeep = CarId("jeep")
    private val garage = Garage().add(civic, "Civic", civicVin).add(jeep, "Old Jeep", scans = listOf(scan(1_700_000_000)))
    private val given = at(1_800_000_000)
    private val sheet = printedSheet(listOf("0688 Harman Kardon", "2TB Sport automatic gearbox"))
    private val civicsSheet = sheet.copy(vin = civicVin)

    private fun Garage.with(car: CarId, sheet: PrintedSheet): Garage {
        val (saved, check) = saveBuildSheet(car, sheet, given)
        assertEquals(SheetCheck.Fits, check)
        return saved
    }

    private fun Garage.sheetOf(car: CarId): BuildSheet? = car(car)?.buildSheet

    @Test
    fun aSheetIsKeptWithTheTimeItWasGivenOnThatCarOnlyAndCanBeRemoved() {
        listOf(sheet, civicsSheet).forEach {
            val saved = garage.with(civic, it)
            assertEquals(BuildSheet(sheet.options, given, civicVin), saved.sheetOf(civic))
            assertEquals(null, saved.sheetOf(jeep))
            assertEquals(garage, saved.removeBuildSheet(civic))
        }
    }

    @Test
    fun aLaterSheetReplacesTheEarlierOne() {
        val sunroof = PrintedSheet(listOf(FactoryOption.of(null, "Sunroof")!!))
        assertEquals(sunroof.options, garage.with(civic, sheet).with(civic, sunroof).sheetOf(civic)?.options)
    }

    @Test
    fun aSheetThatCannotBeKeptIsReportedAndChangesNothing() {
        val refused = listOf(
            Triple(civic, sheet.copy(vin = corollaVin), SheetCheck.AnotherCar(sheet = corollaVin, car = civicVin)),
            Triple(civic, PrintedSheet(emptyList(), civicVin), SheetCheck.NoOptions),
            Triple(CarId("gone"), sheet, SheetCheck.UnknownCar),
        )
        val before = garage.with(civic, sheet)
        refused.forEach { (car, sheet, why) ->
            assertEquals(why, before.checkBuildSheet(car, sheet))
            assertEquals(before to why, before.saveBuildSheet(car, sheet, given))
        }
    }

    @Test
    fun anotherVinClearsTheSheetAndTheSameVinKeepsIt() {
        val saved = garage.with(civic, sheet)
        assertEquals(saved, saved.typeVin(civic, civicVin.value))
        assertEquals(null, saved.typeVin(civic, corollaVin.value).sheetOf(civic))
    }

    @Test
    fun theFirstVinOfACarKeepsTheSheetUnlessTheSheetNamesAnother() {
        listOf(sheet to true, sheet.copy(vin = corollaVin) to true, civicsSheet to false).forEach { (sheet, stays) ->
            val before = garage.delete(civic).with(jeep, sheet)
            val typed = before.typeVin(jeep, corollaVin.value)
            val read = assertIs<Received.Saved>(before.receive(scan(1_700_100_000, carScan(vin = corollaVin)), FilingTarget.UserPicked(jeep))).garage
            assertEquals(listOf(stays, stays), listOf(typed, read).map { it.sheetOf(jeep) != null })
        }
    }

    @Test
    fun theSheetComesBackAfterARestartAndAnOlderFileHasNone() = runTest {
        val file = MemoryFile()
        val saved = garage.with(civic, sheet).with(jeep, sheet)
        GarageStore(file, KeptCopies()).save(saved)
        assertEquals(listOf(civic, jeep).map { saved.sheetOf(it) }, GarageStore(file, KeptCopies()).load().garage.cars.map(SavedCar::buildSheet))
        file.text = """{"cars":[{"id":"civic","name":"Civic"}]}"""
        val older = GarageStore(file, KeptCopies()).load()
        assertEquals(null to emptyList(), older.garage.cars.single().buildSheet to older.problems)
    }

    @Test
    fun aSavedSheetThatCannotBeReadIsReportedAndTheCarStays() = runTest {
        val file = MemoryFile()
        file.text = """{"cars":[{"id":"civic","name":"Civic","buildSheet":{"givenAt":5,"options":[]}}],"introduced":true}"""
        val loaded = GarageStore(file, KeptCopies()).load()
        assertEquals(listOf("Civic" to null), loaded.garage.cars.map { it.name to it.buildSheet })
        assertEquals(listOf<GarageProblem>(GarageProblem.DetailsNotRead("Civic", """{"givenAt":5,"options":[]}""")), loaded.problems)
    }
}
