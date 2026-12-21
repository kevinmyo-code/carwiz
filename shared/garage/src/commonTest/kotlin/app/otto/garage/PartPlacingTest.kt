package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReadings
import app.otto.model.RepairKind
import app.otto.model.UserName
import app.otto.sync.Parts
import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.microseconds
import kotlinx.coroutines.test.runTest

class PartPlacingTest {
    private val civic = CarId("civic")

    private suspend fun partsOf(garage: Garage): Parts = SyncedPhone().holds(garage).parts()

    private suspend fun partsOf(car: SavedCar): Parts = partsOf(Garage(listOf(car)))

    private suspend fun SyncedPhone.civic(): SavedCar = garage().car(civic)!!

    @Test
    fun aWholeGarageComesOutOfAnEmptyPhoneTheSame() = runTest {
        val sent = partsOf(wholeGarage)
        val phone = SyncedPhone()
        assertTrue(phone.take(sent))
        assertEquals(sent, phone.parts())
        assertEquals(sent, phone.reopened().parts())
    }

    @Test
    fun partsThatArriveInAnyOrderAreAllPlaced() = runTest {
        val sent = partsOf(wholeGarage)
        val phone = SyncedPhone()
        phone.take(sent.entries.reversed().associate { it.toPair() })
        assertEquals(sent, phone.parts())
    }

    @Test
    fun placingWhatIsHereAlreadyChangesAndWritesNothing() = runTest {
        val phone = SyncedPhone().holds(wholeGarage)
        phone.take(phone.parts(), marks = null)
        assertEquals(wholeGarage, phone.garage())
        assertEquals(1, phone.file.writes)
    }

    @Test
    fun aNewCarTakesTheAccountsIdAndTheFirstOneIsSelected() = runTest {
        val phone = SyncedPhone()
        phone.take(parts(carKey("a") to """{"name":"A"}""", carKey("b") to """{"name":"B"}"""))
        assertEquals(listOf(CarId("a"), CarId("b")), phone.garage().cars.map { it.id })
        assertEquals(SelectedCar.Own(CarId("a")), phone.garage().selected)
        phone.take(parts(carKey("c") to """{"name":"C"}"""))
        assertEquals(SelectedCar.Own(CarId("a")), phone.garage().selected)
    }

    @Test
    fun aNewCarWhoseIdIsTakenHereGetsAFreeOne() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(bareCar.copy(syncedAs = AccountCarId("other")))))
        phone.take(parts(carKey("bare") to """{"name":"Theirs"}"""))
        val (mine, theirs) = phone.garage().cars
        assertEquals("New car" to "Theirs", mine.name to theirs.name)
        assertTrue(mine.id != theirs.id)
        assertEquals(setOf(carKey("other"), carKey("bare")), phone.parts().keys)
    }

    @Test
    fun aCarHereTakesTheNewNameAndVinAndKeepsItsDecodeOnlyWithTheSameVin() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(decode = VinDecode.UnknownVin))))
        phone.take(parts(carKey("civic") to """{"name":"Old Civic","vin":"${civicVin.value}"}"""))
        assertEquals(wholeCivic.copy(name = "Old Civic", decode = VinDecode.UnknownVin), phone.civic())
        phone.take(parts(carKey("civic") to """{"name":"Old Civic","vin":"${corollaVin.value}"}"""))
        assertEquals(wholeCivic.copy(name = "Old Civic", vin = corollaVin), phone.civic())
    }

    @Test
    fun partsOfACarThatIsNotHereAreNotPlaced() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(bareCar)))
        phone.take(partsOf(wholeCivic) - carKey("civic"))
        assertEquals(listOf(bareCar), phone.garage().cars)
    }

    @Test
    fun aPieceThatChangedReplacesTheOneHereAndLeavesTheRest() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        phone.take(
            parts(
                carKey("civic", "details") to """{"notKnown":{"Fuel":5}}""",
                carKey("civic", "odometer") to """{"told":{"miles":9,"at":5}}""",
                carKey("civic", "upkeep") to """{"offeredAt":5}""",
                carKey("civic", "clear", "1700000200000") to """{"at":1700000200000,"before":["P0171"],"end":"Cleared"}""",
            ),
        )
        val expected = wholeCivic.copy(
            told = CarDetails.None,
            notKnown = mapOf(CriticalDetail.Fuel to ms(5)),
            odometers = OdometerReadings.of(told(9, 5)),
            maintenance = MaintenanceLog(wholeCivic.maintenance.entries, offeredAt = ms(5)),
            clears = listOf(CodeClear(ms(1_700_000_200_000), listOf(dtc("P0171")), ClearEnd.Cleared, null)),
        )
        assertEquals(expected, phone.civic())
    }

    @Test
    fun newEntriesAndClearsGoBehindTheOnesHere() = runTest {
        val early = CodeClear(ms(5), listOf(dtc("P0420")), ClearEnd.Cleared, null)
        val belt = oilOnADay.copy(source = EntrySource.App)
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        phone.take(partsOf(wholeCivic.copy(clears = listOf(early), maintenance = MaintenanceLog(listOf(belt)))))
        assertEquals(listOf(clearThatCameBack, early), phone.civic().clears)
        assertEquals(wholeCivic.maintenance.entries + belt, phone.civic().maintenance.entries)
    }

    @Test
    fun aSecondEntryOfTheSameWorkIsAddedOnceBesideTheFirst() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(maintenance = MaintenanceLog(listOf(oilOnADay))))))
        val twice = partsOf(wholeCivic.copy(maintenance = MaintenanceLog(listOf(oilOnADay, oilOnADay))))
        repeat(2) { phone.take(twice) }
        assertEquals(listOf(oilOnADay, oilOnADay), phone.civic().maintenance.entries)
    }

    @Test
    fun anEntryWithAFieldFromANewerAppIsNotAddedTwice() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(maintenance = MaintenanceLog(listOf(wipersAWhileAgo))))))
        val key = phone.parts().keys.single { "entry" in it.names }
        phone.take(parts(key to """{"description":"New wipers","source":"App","monthsAgo":2,"toldAt":1700000000123,"photo":"x"}"""))
        assertEquals(listOf(wipersAWhileAgo), phone.civic().maintenance.entries)
    }

    @Test
    fun scansAreSortedByTimeAndOnlyTheNewestStay() = runTest {
        fun scans(range: IntRange) = range.map { Scan(ms(it.toLong()), bareScan.reads) }
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(scans = scans(100..299)))))
        phone.take(partsOf(wholeCivic.copy(scans = scans(0..149) + scans(300..309))))
        assertEquals((110L..309L).toList(), phone.civic().scans.map { it.at.toEpochMilliseconds() })
    }

    @Test
    fun diagnosesAreSortedByTheCallAndOnlyTheNewestStay() = runTest {
        fun diagnoses(range: IntRange) = range.map { openDiagnosis.copy(call = ms(it.toLong())) }
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(diagnoses = diagnoses(10..29)))))
        phone.take(partsOf(wholeCivic.copy(diagnoses = diagnoses(0..14) + diagnoses(30..32))))
        assertEquals((13L..32L).toList(), phone.civic().diagnoses.map { it.call.toEpochMilliseconds() })
    }

    @Test
    fun aScanThatArrivesJudgesNoFixAndReadsNoOdometer() = runTest {
        val fixed = openDiagnosis.copy(codes = setOf(dtc("P0171")), state = DiagnosisState.Fixed(Fix(oilOnADay, RepairKind.VacuumLeak)))
        val before = wholeCivic.copy(scans = emptyList(), clears = emptyList(), odometers = OdometerReadings.None, diagnoses = listOf(fixed))
        val cleanMuchLater = Scan(ms(1_900_000_000_000), carScan(civicVin, odometer = kilometres(100_000.0)))
        val phone = SyncedPhone().holds(Garage(listOf(before)))
        phone.take(partsOf(before.copy(scans = listOf(cleanMuchLater))))
        assertEquals(before.copy(scans = listOf(cleanMuchLater)), phone.civic())
    }

    @Test
    fun aJudgedDiagnosisThatArrivesIsWithheldHere() = runTest {
        val phone = SyncedPhone()
        phone.take(partsOf(wholeCivic))
        assertEquals(OutcomeCopy.Withheld, (phone.civic().diagnoses.first().state as DiagnosisState.Failed).copy)
    }

    @Test
    fun aDiagnosisJudgedHereWithTheSameResultKeepsThisPhonesCopy() = runTest {
        val failed = failedDiagnosis.state as DiagnosisState.Failed
        suspend fun copyAfter(arrived: DiagnosisState): OutcomeCopy {
            val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
            phone.take(partsOf(wholeCivic.copy(diagnoses = listOf(failedDiagnosis.copy(state = arrived)))))
            return (phone.civic().diagnoses.first().state as DiagnosisState.Judged).copy
        }
        assertEquals(OutcomeCopy.Due("outcome-1"), copyAfter(failed.copy(at = ms(1_700_900_000_009))))
        assertEquals(OutcomeCopy.Withheld, copyAfter(DiagnosisState.Confirmed(oilFix, ms(1_700_900_000_009))))
    }

    @Test
    fun aFixWhoseEntryWasSavedWithAFinerClockStillFollowsItsEntry() = runTest {
        val fine = wipersAWhileAgo.copy(done = DoneWhen.About(2, ms(1_700_000_000_123) + 456.microseconds))
        val phone = SyncedPhone().holds(Garage(listOf(bareCar.copy(id = civic, maintenance = MaintenanceLog(listOf(fine))))))
        phone.take(partsOf(wholeCivic.copy(diagnoses = listOf(failedDiagnosis))).filterKeys { "diagnosis" in it.names })
        phone.saved.update { it.deleteService(civic, 0, fine) }
        assertEquals(DiagnosisState.Open, phone.civic().diagnoses.single().state)
    }

    @Test
    fun whatStaysOnThisPhoneIsNotTouchedByWhatArrives() = runTest {
        val here = Garage(listOf(bareCar), SelectedCar.AnotherCar(bareCar.id), mapOf("00:11" to cloneProfile), userName = UserName.Known("Sam"))
        val phone = SyncedPhone().holds(here)
        phone.take(partsOf(wholeGarage))
        assertEquals(here.copy(cars = phone.garage().cars, introduced = true), phone.garage())
    }

    @Test
    fun removedPartsGoAndTheRestStays() = runTest {
        val phone = SyncedPhone().holds(wholeGarage)
        val everyPiece = phone.parts().keys.filter { it.names.size > 2 }.toSet()
        everyPiece.forEach { key ->
            val one = SyncedPhone().holds(wholeGarage)
            val before = one.parts()
            one.take(remove = setOf(key))
            assertEquals(before.size - 1, one.parts().size, key.toString())
            if ("entry" !in key.names) assertEquals(before - key, one.parts())
        }
        phone.take(remove = everyPiece + partKey("introduced"))
        assertEquals(parts(carKey("civic") to """{"name":"Dad's Civic","vin":"${civicVin.value}"}""", carKey("bare") to """{"name":"New car"}"""), phone.parts())
        assertEquals(false, phone.garage().introduced)
    }

    @Test
    fun aRemovedCarTakesEverythingItOwnsAndAnotherCarIsSelected() = runTest {
        val phone = SyncedPhone().holds(wholeGarage)
        phone.take(remove = setOf(carKey("civic")))
        assertEquals(parts(partKey("introduced") to "true", carKey("bare") to """{"name":"New car"}"""), phone.parts())
        assertEquals(SelectedCar.Own(CarId("bare")), phone.garage().selected)
    }

    @Test
    fun removingWhatIsNotHereChangesNothing() = runTest {
        val phone = SyncedPhone().holds(wholeGarage)
        phone.take(remove = setOf(carKey("other"), carKey("other", "details"), carKey("civic", "scan", "5"), carKey("civic", "somethingNew"), partKey("somethingNew")), marks = null)
        assertEquals(wholeGarage, phone.garage())
        assertEquals(1, phone.file.writes)
    }

    @Test
    fun aPieceThatIsRemovedAndPutInOneStepIsTheNewOne() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        phone.take(parts(carKey("civic", "odometer") to """{"told":{"miles":9,"at":5}}"""), remove = setOf(carKey("civic", "odometer")))
        assertEquals(Miles(9), phone.civic().odometers.current?.miles)
    }
}
