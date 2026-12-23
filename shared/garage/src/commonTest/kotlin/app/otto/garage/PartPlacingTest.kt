package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.Build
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
import app.otto.model.OdometerReadings
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.UserName
import app.otto.sync.Arriving
import app.otto.sync.Parts
import app.otto.sync.PartsChange
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Instant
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
    fun partsThatArriveOneAtATimeAreAllPlaced() = runTest {
        val sent = partsOf(wholeGarage)
        val (cars, facts) = sent.entries.partition { it.key.names.size == 2 }
        listOf(facts, facts.reversed(), facts.shuffled(Random(1))).forEach { order ->
            val phone = SyncedPhone()
            (cars + order).forEach { (key, body) -> phone.take(mapOf(key to body)) }
            assertEquals(sent, phone.parts())
        }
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
        phone.take(parts(carKey("a") to "{}", carKey("b") to "{}"))
        assertEquals(listOf(CarId("a"), CarId("b")), phone.garage().cars.map { it.id })
        assertEquals(SelectedCar.Own(CarId("a")), phone.garage().selected)
        phone.take(parts(carKey("c") to "{}"))
        assertEquals(SelectedCar.Own(CarId("a")), phone.garage().selected)
    }

    @Test
    fun aNewCarWhoseIdIsTakenHereGetsAFreeOne() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(bareCar.copy(syncedAs = AccountCarId("other")))))
        phone.take(parts(carKey("bare") to "{}", carKey("bare", "name") to """{"name":"Theirs"}"""))
        val (mine, theirs) = phone.garage().cars
        assertEquals("New car" to "Theirs", mine.name to theirs.name)
        assertTrue(mine.id != theirs.id)
        assertEquals(setOf(carKey("other"), carKey("bare"), carKey("bare", "name")), phone.parts().keys)
    }

    @Test
    fun aNewCarIsUnnamedUntilItsNameArrives() = runTest {
        val phone = SyncedPhone()
        phone.take(parts(carKey("a") to """{"vin":"${civicVin.value}"}"""))
        assertEquals(listOf(SavedCar(CarId("a"), "New car", civicVin, emptyList())), phone.garage().cars)
        phone.take(parts(carKey("a", "name") to """{"name":"Track car"}"""))
        assertEquals(listOf(SavedCar(CarId("a"), "Track car", civicVin, emptyList())), phone.garage().cars)
    }

    @Test
    fun aNewVinDropsTheDecodeAndTheSameVinKeepsIt() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(decode = VinDecode.UnknownVin))))
        phone.take(parts(carKey("civic") to """{"vin":"${civicVin.value}","colour":"red"}"""))
        assertEquals(wholeCivic.copy(decode = VinDecode.UnknownVin), phone.civic())
        phone.take(parts(carKey("civic") to """{"vin":"${corollaVin.value}"}"""))
        assertEquals(wholeCivic.copy(vin = corollaVin, buildSheet = null), phone.civic())
    }

    @Test
    fun aBuildSheetForAnotherVinThanTheCarNowHasIsDroppedAndTheAccountHearsOfIt() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(bareCar.copy(vin = corollaVin))))
        val stale = parts(carKey("bare", "buildSheet") to """{"givenAt":5,"vin":"${civicVin.value}","options":[{"name":"Sunroof"}]}""")
        var agreed: Parts = emptyMap()
        phone.synced.update(Arriving.Nothing) { PartsChange(stale, emptySet()) { placed -> someMarks.also { agreed = placed } } }
        assertEquals(stale.keys, agreed.keys - phone.parts().keys)
        assertEquals(null, phone.garage().cars.single().buildSheet)
    }

    @Test
    fun aNameThatArrivesKeepsWhoMadeItAndNoOtherIsMadeFromTheDetails() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        phone.take(parts(carKey("civic", "name") to """{"name":"Honda","byOtto":true}"""))
        assertEquals(wholeCivic.copy(name = "Honda", nameByOtto = true), phone.civic())
        phone.take(parts(carKey("civic", "name") to """{"name":"Track car"}"""))
        assertEquals(wholeCivic.copy(name = "Track car", nameByOtto = false), phone.civic())
    }

    @Test
    fun partsOfACarThatIsNotHereAreNotPlaced() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(bareCar)))
        phone.take(partsOf(wholeCivic) - carKey("civic"))
        assertEquals(listOf(bareCar), phone.garage().cars)
    }

    @Test
    fun aFactThatChangedReplacesTheOneHereAndLeavesTheRest() = runTest {
        val told = wholeCivic.told
        val log = wholeCivic.maintenance
        val changed = listOf(
            Triple(listOf("told", "make"), """{"make":"Toyota"}""", wholeCivic.copy(told = told.copy(make = "Toyota"))),
            Triple(listOf("told", "model"), """{"model":"Corolla"}""", wholeCivic.copy(told = told.copy(model = "Corolla"))),
            Triple(listOf("told", "year"), """{"year":2018}""", wholeCivic.copy(told = told.copy(year = 2018))),
            Triple(listOf("told", "engine"), """{"electricMotor":true}""", wholeCivic.copy(told = told.copy(engine = Engine.ElectricMotor))),
            Triple(listOf("told", "fuel"), """{"fuel":"Hybrid"}""", wholeCivic.copy(told = told.copy(fuel = Fuel.Hybrid))),
            Triple(listOf("told", "build"), """{"build":{"trim":"LX"}}""", wholeCivic.copy(told = told.copy(build = Build("LX")))),
            Triple(listOf("notKnown", "Odometer"), """{"at":1800000000000}""", wholeCivic.copy(notKnown = mapOf(CriticalDetail.Odometer to ms(1_800_000_000_000)))),
            Triple(listOf("odometer", "told"), """{"miles":12005,"at":5}""", wholeCivic.copy(odometers = OdometerReadings.saved(told(12_005, 5), wholeCivic.odometers.car, false))),
            Triple(listOf("odometer", "car"), """{"miles":57990,"at":5}""", wholeCivic.copy(odometers = OdometerReadings.saved(wholeCivic.odometers.told, carRead(57_990, 5), false))),
            Triple(
                listOf("interval", "TireRotation"),
                """{"months":9}""",
                wholeCivic.copy(maintenance = log.copy(intervals = log.intervals + (ServiceItem.TireRotation to ServiceInterval.of(null, 9)!!))),
            ),
            Triple(
                listOf("interval", "OilChange"),
                """{"months":9}""",
                wholeCivic.copy(maintenance = log.copy(intervals = mapOf(ServiceItem.OilChange to ServiceInterval.of(null, 9)!!))),
            ),
            Triple(
                listOf("serviceNotKnown", "TireRotation"),
                """{"at":5}""",
                wholeCivic.copy(maintenance = log.copy(notKnown = log.notKnown + (ServiceItem.TireRotation to ms(5)))),
            ),
            Triple(listOf("quickCheck"), """{"at":5}""", wholeCivic.copy(maintenance = log.copy(offeredAt = ms(5)))),
            Triple(
                listOf("buildSheet"),
                """{"givenAt":5,"options":[{"name":"Sunroof"}]}""",
                wholeCivic.copy(buildSheet = BuildSheet(listOf(FactoryOption.of(null, "Sunroof")!!), ms(5))),
            ),
            Triple(
                listOf("clear", "1700000200000"),
                """{"at":1700000200000,"before":["P0171"],"end":"Cleared"}""",
                wholeCivic.copy(clears = listOf(CodeClear(ms(1_700_000_200_000), listOf(dtc("P0171")), ClearEnd.Cleared, null))),
            ),
        )
        changed.forEach { (names, body, expected) ->
            val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
            phone.take(parts(carKey("civic", *names.toTypedArray()) to body))
            assertEquals(expected, phone.civic(), names.toString())
        }
    }

    @Test
    fun aDetailThatIsNowToldIsNoLongerNotKnownWhicheverArrivesFirst() = runTest {
        val make = parts(carKey("bare", "told", "make") to """{"make":"Honda"}""")
        val notKnown = parts(carKey("bare", "notKnown", "Make") to """{"at":5}""", carKey("bare", "notKnown", "Fuel") to """{"at":5}""")
        listOf(listOf(make, notKnown), listOf(notKnown, make), listOf(make + notKnown)).forEach { arrivals ->
            val phone = SyncedPhone().holds(Garage(listOf(bareCar)))
            arrivals.forEach { phone.take(it) }
            assertEquals(mapOf(CriticalDetail.Fuel to ms(5)), phone.garage().cars.single().notKnown)
        }
    }

    @Test
    fun anOdometerReadAtOrAfterTheUserDidNotKnowItEndsTheNotKnownMark() = runTest {
        suspend fun notKnownAt5After(reading: OdometerReading): Map<CriticalDetail, Instant> {
            val phone = SyncedPhone().holds(Garage(listOf(bareCar.copy(notKnown = mapOf(CriticalDetail.Odometer to ms(5))))))
            phone.take(partsOf(bareCar.copy(odometers = OdometerReadings.of(reading))) - carKey("bare"))
            return phone.garage().cars.single().notKnown
        }
        assertEquals(mapOf(CriticalDetail.Odometer to ms(5)), notKnownAt5After(told(9, 4)))
        assertEquals(emptyMap(), notKnownAt5After(told(9, 5)))
        assertEquals(emptyMap(), notKnownAt5After(carRead(9, 6)))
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
    fun scansAreSortedByTimeAndAllStay() = runTest {
        fun scans(range: IntRange) = range.map { Scan(ms(it.toLong()), bareScan.reads) }
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(scans = scans(100..299)))))
        phone.take(partsOf(wholeCivic.copy(scans = scans(0..149) + scans(300..309))))
        assertEquals((0L..309L).toList(), phone.civic().scans.map { it.at.toEpochMilliseconds() })
    }

    @Test
    fun diagnosesAreSortedByTheCallAndOnlyTheNewestStay() = runTest {
        fun diagnoses(range: IntRange) = range.map { openDiagnosis.copy(call = ms(it.toLong()), codes = setOf(dtc("P0${100 + it}"))) }
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(diagnoses = diagnoses(10..29)))))
        phone.take(partsOf(wholeCivic.copy(diagnoses = diagnoses(0..14) + diagnoses(30..32))))
        assertEquals((13L..32L).toList(), phone.civic().diagnoses.map { it.call.toEpochMilliseconds() })
    }

    @Test
    fun aScanThatArrivesJudgesNoFixAndReadsNoOdometer() = runTest {
        val fixed = openDiagnosis.copy(codes = setOf(dtc("P0171")), state = DiagnosisState.Fixed(Fix(FixSource.Logged(oilOnADay, ms(1_800_000_000_000)), RepairKind.VacuumLeak)))
        val before = wholeCivic.copy(scans = emptyList(), clears = emptyList(), odometers = OdometerReadings.None, diagnoses = listOf(fixed))
        val cleanMuchLater = Scan(ms(1_900_000_000_000), carScan(civicVin, odometer = kilometres(100_000.0)))
        val phone = SyncedPhone().holds(Garage(listOf(before)))
        phone.take(partsOf(before.copy(scans = listOf(cleanMuchLater))))
        assertEquals(before.copy(scans = listOf(cleanMuchLater)), phone.civic())
    }

    @Test
    fun aDiagnosisFromAnotherPhoneIsLeftForThatPhoneToTellTheServer() = runTest {
        val phone = SyncedPhone()
        phone.take(partsOf(wholeCivic))
        assertEquals(List(3) { OutcomeCopy.FromOtherPhone }, phone.civic().diagnoses.map { it.upload })
        phone.saved.update { it.repairAnswered(civic, answeredLeak.call, RepairKind.OilPanGasket, DriverAnswer(RepairWorked.Yes, ms(1_700_000_400_000), AnsweredBy.Tap)) }
        assertEquals(OutcomeCopy.FromOtherPhone, phone.civic().diagnoses.single { it.symptom != null }.upload)
    }

    @Test
    fun theNextCallAboutTheSameCodesHereIsToldByThisPhone() = runTest {
        val phone = SyncedPhone()
        phone.take(partsOf(wholeCivic))
        phone.saved.update { it.diagnosed(civic, ms(1_800_000_000_000), openDiagnosis.codes, openDiagnosis.kinds) }
        assertEquals(OutcomeCopy.Undecided(), phone.civic().diagnoses.single { it.codes == openDiagnosis.codes }.upload)
    }

    @Test
    fun aDiagnosisMadeHereIsToldAgainWhenAnotherPhoneChangesWhatItTells() = runTest {
        val sent = failedDiagnosis.copy(upload = OutcomeCopy.Sent("outcome-1"))
        suspend fun copyAfter(arrived: DiagnosisState): OutcomeCopy {
            val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(diagnoses = listOf(sent)))))
            phone.take(partsOf(wholeCivic.copy(diagnoses = listOf(sent.copy(state = arrived)))))
            return phone.civic().diagnoses.single().upload
        }
        val failed = sent.state as DiagnosisState.Failed
        assertEquals(sent.upload, copyAfter(failed.copy(answer = DriverAnswer(RepairWorked.NotSure, ms(1_700_800_000_000), AnsweredBy.Tap))))
        assertEquals(OutcomeCopy.Undecided("outcome-1"), copyAfter(DiagnosisState.Confirmed(oilFix, ms(1_700_900_000_009), FixProof.Scan)))
        assertEquals(OutcomeCopy.Undecided("outcome-1"), copyAfter(DiagnosisState.Open))
    }

    @Test
    fun aDiagnosisMadeHereKeepsTheVersionThatMadeItWhenAnotherPhoneChangesIt() = runTest {
        val made = openDiagnosis.copy(appVersion = "0.9.0")
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(diagnoses = listOf(made)))))
        phone.take(partsOf(wholeCivic.copy(diagnoses = listOf(made.copy(state = DiagnosisState.Fixed(oilFix))))))
        val changed = phone.civic().diagnoses.single()
        assertEquals(DiagnosisState.Fixed(oilFix) to "0.9.0", changed.state to changed.appVersion)
    }

    @Test
    fun anEntryThatChangesHowSureTheResultIsCountsWhicheverPhoneAddsOrDeletesIt() = runTest {
        val sent = failedDiagnosis.copy(upload = OutcomeCopy.Sent("outcome-1"))
        val other = wipersAWhileAgo.copy(work = ServiceWork.Described.of("New plugs")!!)
        fun with(vararg entries: ServiceEntry) = wholeCivic.copy(diagnoses = listOf(sent), maintenance = MaintenanceLog(entries.toList()))
        val phone = SyncedPhone().holds(Garage(listOf(with(wipersAWhileAgo))))
        phone.take(partsOf(with(wipersAWhileAgo, other)))
        assertEquals(OutcomeCopy.Undecided("outcome-1"), phone.civic().diagnoses.single().upload)
        phone.holds(Garage(listOf(with(wipersAWhileAgo, other))))
        phone.take(remove = partsOf(with(wipersAWhileAgo, other)).keys - partsOf(with(wipersAWhileAgo)).keys)
        assertEquals(OutcomeCopy.Undecided("outcome-1"), phone.civic().diagnoses.single().upload)
    }

    @Test
    fun aRepairKeepsItsGradeAndItsAnswerWhenItsEntryAndItsCallWereSavedWithAFinerClock() = runTest {
        val fine = 456.microseconds
        val entry = wipersAWhileAgo.copy(done = DoneWhen.About(2, ms(1_700_000_000_123) + fine))
        val here = openDiagnosis.copy(call = openDiagnosis.call + fine)
        val phone = SyncedPhone().holds(Garage(listOf(bareCar.copy(id = civic, maintenance = MaintenanceLog(listOf(entry)), diagnoses = listOf(here)))))
        phone.take(partsOf(wholeCivic.copy(diagnoses = listOf(openDiagnosis.copy(state = DiagnosisState.Fixed(oilFix))))).filterKeys { "diagnosis" in it.names })
        phone.saved.update { it.repairAnswered(civic, here.call, oilFix.kind, DriverAnswer(RepairWorked.Yes, oilFix.at + 1.days, AnsweredBy.Voice)) }
        assertEquals(FixGrade.Bronze, phone.civic().let { it.diagnoses.single().grade(it.maintenance.entries) })
    }

    @Test
    fun aFixWhoseEntryWasSavedWithAFinerClockStillFollowsItsEntry() = runTest {
        val fine = wipersAWhileAgo.copy(done = DoneWhen.About(2, ms(1_700_000_000_123) + 456.microseconds))
        val phone = SyncedPhone().holds(Garage(listOf(bareCar.copy(id = civic, maintenance = MaintenanceLog(listOf(fine))))))
        phone.take(partsOf(wholeCivic.copy(diagnoses = listOf(failedDiagnosis))).filterKeys { "diagnosis" in it.names })
        phone.saved.update { it.deleteService(civic, fine) }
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
    fun aPieceThatIsRemovedAndPutInOneStepIsTheNewOne() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        phone.take(parts(carKey("civic", "odometer", "told") to """{"miles":9,"at":5}"""), remove = setOf(carKey("civic", "odometer", "told")))
        assertEquals(told(9, 5), phone.civic().odometers.told)
    }

    @Test
    fun aConfirmedConflictStaysConfirmedWhicheverHalfOfItComesFirst() = runTest {
        val halves = partsOf(wholeCivic).filterKeys { it.names.getOrNull(2) == "odometer" }.toList()
        assertEquals(2, halves.size)
        for (order in listOf(halves, halves.reversed())) {
            val phone = SyncedPhone().holds(Garage(listOf(wholeCivic.copy(odometers = OdometerReadings.None))))
            phone.take(order.toMap())
            assertEquals(wholeCivic.odometers, phone.civic().odometers)
        }
    }

    @Test
    fun aCorrectedMileageEndsAConflictThatTheCarsHalfStillCallsConfirmed() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        phone.take(parts(carKey("civic", "odometer", "told") to """{"miles":11990,"at":1700000000000}"""))
        assertEquals(OdometerReadings.of(told(11_990, 1_700_000_000_000), wholeCivic.odometers.car), phone.civic().odometers)
        assertEquals("""{"miles":12000,"at":1700000000123}""", phone.parts()[carKey("civic", "odometer", "car")].toString())
    }
}
