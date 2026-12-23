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
import app.otto.model.Miles
import app.otto.model.OdometerReadings
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.sync.PartKey
import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

private const val OIL = """{"item":"OilChange","source":"Call","doneOn":"2026-03-20","miles":58000,"cost":4999,"doneBy":"Joe's \"Garage\"","note":"0W-20, é"}"""
private const val WIPERS = """{"description":"New wipers","source":"App","monthsAgo":2,"toldAt":1700000000123}"""

class PartJsonTest {
    private suspend fun jsonOf(garage: Garage): Map<PartKey, String> = SyncedPhone().holds(garage).parts().mapValues { it.value.toString() }

    private suspend fun jsonOf(car: SavedCar): Map<PartKey, String> = jsonOf(Garage(listOf(car)))

    @Test
    fun aChangeToTheTextOfAFullPartBreaksPhonesWithAnotherVersion() = runTest {
        val expected = mapOf(
            partKey("introduced") to "true",
            carKey("civic") to """{"vin":"19XFC2F59GE000002"}""",
            carKey("civic", "name") to """{"name":"Dad's Civic"}""",
            carKey("civic", "told", "make") to """{"make":"Honda"}""",
            carKey("civic", "told", "model") to """{"model":"Civic"}""",
            carKey("civic", "told", "year") to """{"year":2016}""",
            carKey("civic", "told", "engine") to
                """{"liters":1.5,"cylinders":4,"engineCode":"L15B7","induction":"Turbocharged","engineName":"Earth Dreams"}""",
            carKey("civic", "told", "fuel") to """{"fuel":"Gasoline"}""",
            carKey("civic", "told", "build") to
                """{"build":{"trim":"EX-T","series":"10th","body":"Sedan","drive":"FrontWheel","gearbox":"Cvt","speeds":7}}""",
            carKey("civic", "notKnown", "Odometer") to """{"at":1700000000124}""",
            carKey("civic", "odometer", "told") to """{"miles":58000,"at":1700000000000}""",
            carKey("civic", "odometer", "car") to """{"miles":12000,"at":1700000000123,"conflictConfirmed":true}""",
            carKey("civic", "interval", "OilChange") to """{"miles":3000,"months":3}""",
            carKey("civic", "serviceNotKnown", "BrakePads") to """{"at":1700000000002}""",
            carKey("civic", "quickCheck") to """{"at":1700000000003}""",
            carKey("civic", "entry", OIL) to """{"entry":$OIL,"copies":2}""",
            carKey("civic", "entry", WIPERS) to """{"entry":$WIPERS}""",
            carKey("civic", "scan", "1700000000123") to """{"at":1700000000123,"vin":{"value":"19XFC2F59GE000002"},"stored":{"value":["P0171"]},""" +
                """"pending":{"failure":"TimedOut"},"permanent":{"failure":"AdapterError","message":"CAN ERROR"},""" +
                """"readiness":{"value":{"checkEngineLightOn":true,"storedCodeCount":0,"monitors":{"Misfire":"Complete"}}},""" +
                """"odometer":{"value":{"kilometres":93341.5}},"freezeFrame":{"value":{"type":"stored","code":"P0171",""" +
                """"values":{"EngineLoad":{"value":42.5},"VehicleSpeed":{"failure":"NoData"}},"oxygenSensors":"TwoBanksOfFour"}},""" +
                """"bmwEngine":{"value":{"type":"read","service":"Uds","faults":[{"code":"2D5A","status":47}]}}}""",
            carKey("civic", "scan", "1700000100000") to """{"at":1700000100000,"vin":{"failure":"NoData"},"stored":{"failure":"NoData"},""" +
                """"pending":{"failure":"NoData"},"permanent":{"failure":"NoData"},"readiness":{"failure":"NoData"}}""",
            carKey("civic", "clear", "1700000200000") to """{"at":1700000200000,"before":["P0171"],"end":"CameBack","cameBack":["P0171"],"miles":58010}""",
            carKey("civic", "diagnosis", "1700000250000") to """{"call":1700000250000,"codes":["P0171","P0174"],"kinds":["vacuum_leak","maf_sensor"],""" +
                """"state":"Failed","miles":58020,"fix":$WIPERS,"fixKind":"vacuum_leak","endedAt":1700900000000,"codesBack":["P0171"],"proof":"Scan"}""",
            carKey("civic", "diagnosis", "1700000260000") to """{"call":1700000260000,"kinds":["oil_pan_gasket"],"state":"Fixed","fixKind":"oil_pan_gasket",""" +
                """"symptom":"leak","fixToldAt":1700000270000,"answer":{"worked":"not_sure","at":1700000280000,"by":"tap"},"asks":[1700000270001,1700000270002]}""",
            carKey("civic", "diagnosis", "1700000300000") to """{"call":1700000300000,"codes":["P0302"],"kinds":["ignition_coil"],"state":"Open"}""",
            carKey("civic", "buildSheet") to """{"givenAt":1700000400000,"vin":"19XFC2F59GE000002","options":[{"code":"688","name":"Harman Kardon"},{"name":"18\" wheels, é"}]}""",
            carKey("bare") to "{}",
            carKey("tesla") to "{}",
            carKey("tesla", "name") to """{"name":"Tesla Model 3","byOtto":true}""",
            carKey("tesla", "told", "make") to """{"make":"Tesla"}""",
            carKey("tesla", "told", "model") to """{"model":"Model 3"}""",
            carKey("tesla", "told", "engine") to """{"electricMotor":true}""",
            carKey("tesla", "notKnown", "Year") to """{"at":1700000000005}""",
        )
        assertEquals(expected, jsonOf(wholeGarage))
    }

    @Test
    fun aChangeToTheTextOfAPartWithOneFieldBreaksPhonesWithAnotherVersion() = runTest {
        suspend fun part(car: SavedCar, vararg names: String) =
            jsonOf(car).filterKeys { it.names.size > 2 }.also { assertEquals(setOf(carKey("bare", *names)), it.keys) }.values.single()

        assertEquals("""{"liters":1.5}""", part(bareCar.copy(told = CarDetails.None.copy(engine = Engine.Combustion(1.5, null))), "told", "engine"))
        assertEquals("""{"build":{"trim":"EX-T"}}""", part(bareCar.copy(told = CarDetails.None.copy(build = Build("EX-T"))), "told", "build"))
        assertEquals("""{"miles":9,"at":5}""", part(bareCar.copy(odometers = OdometerReadings.of(told(9, 5))), "odometer", "told"))
        assertEquals("""{"miles":9,"at":5}""", part(bareCar.copy(odometers = OdometerReadings.of(carRead(9, 5))), "odometer", "car"))
        val milesOnly = mapOf(ServiceItem.BrakePads to ServiceInterval.of(Miles(900), null)!!)
        assertEquals("""{"miles":900}""", part(bareCar.copy(maintenance = MaintenanceLog(intervals = milesOnly)), "interval", "BrakePads"))
        val monthsOnly = mapOf(ServiceItem.BrakePads to ServiceInterval.of(null, 9)!!)
        assertEquals("""{"months":9}""", part(bareCar.copy(maintenance = MaintenanceLog(intervals = monthsOnly)), "interval", "BrakePads"))
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 3, 20)), null, EntrySource.App)
        val bareOil = """{"item":"OilChange","source":"App","doneOn":"2026-03-20"}"""
        val sheet = BuildSheet(listOf(FactoryOption.of(null, "Sunroof")!!), ms(5))
        assertEquals("""{"givenAt":5,"options":[{"name":"Sunroof"}]}""", part(bareCar.copy(buildSheet = sheet), "buildSheet"))
        assertEquals("""{"entry":$bareOil}""", part(bareCar.copy(maintenance = MaintenanceLog(listOf(oil))), "entry", bareOil))
    }

    @Test
    fun aChangeToAKeyThatNamesADetailOrAServiceBreaksPhonesWithAnotherVersion() = runTest {
        val car = bareCar.copy(
            notKnown = CriticalDetail.entries.associateWith { ms(5) },
            maintenance = MaintenanceLog(
                notKnown = ServiceItem.entries.associateWith { ms(5) },
                intervals = ServiceItem.entries.associateWith { ServiceInterval.of(null, 9)!! },
            ),
        )
        val services = listOf("OilChange", "TireRotation", "BrakePads")
        val expected = listOf("Make", "Model", "Year", "Engine", "Fuel", "Odometer").map { carKey("bare", "notKnown", it) } +
            services.map { carKey("bare", "serviceNotKnown", it) } + services.map { carKey("bare", "interval", it) } + carKey("bare")
        assertEquals(expected.toSet(), jsonOf(car).keys)
    }

    @Test
    fun aChangeToTheTextOfAClearOrADiagnosisWithNothingOptionalBreaksPhonesWithAnotherVersion() = runTest {
        val car = bareCar.copy(
            clears = listOf(CodeClear(ms(5), listOf(dtc("P0171")), ClearEnd.Cleared, null)),
            diagnoses = listOf(openDiagnosis.copy(state = DiagnosisState.Confirmed(oilFix, ms(6), FixProof.Scan))),
        )
        assertEquals("""{"at":5,"before":["P0171"],"end":"Cleared"}""", jsonOf(car)[carKey("bare", "clear", "5")])
        assertEquals(
            """{"call":1700000300000,"codes":["P0302"],"kinds":["ignition_coil"],"state":"Confirmed","fix":$WIPERS,"fixKind":"vacuum_leak","endedAt":6,"proof":"Scan"}""",
            jsonOf(car)[carKey("bare", "diagnosis", "1700000300000")],
        )
    }

    @Test
    fun aChangeToTheTextOfTheMomentARepairCountsFromBreaksPhonesWithAnotherVersion() = runTest {
        val counted = DiagnosisState.Fixed(Fix(FixSource.Logged(wipersAWhileAgo, ms(7)), RepairKind.VacuumLeak))
        assertEquals(
            """{"call":1700000300000,"codes":["P0302"],"kinds":["ignition_coil"],"state":"Fixed","fix":$WIPERS,"fixKind":"vacuum_leak","fixCountedFrom":7}""",
            jsonOf(bareCar.copy(diagnoses = listOf(openDiagnosis.copy(state = counted))))[carKey("bare", "diagnosis", "1700000300000")],
        )
    }

    @Test
    fun aChangeToTheTextOfAJudgementBreaksPhonesWithAnotherVersion() = runTest {
        suspend fun ending(state: DiagnosisState, copy: OutcomeCopy) =
            jsonOf(bareCar.copy(diagnoses = listOf(openDiagnosis.copy(state = state, upload = copy))))[carKey("bare", "diagnosis", "1700000300000")]
                ?.substringAfter(""""fixKind":"vacuum_leak",""")

        val yes = DriverAnswer(RepairWorked.Yes, ms(5), AnsweredBy.Voice)
        val said = """"answer":{"worked":"yes","at":5,"by":"voice"}"""
        assertEquals(
            """"endedAt":6,$said,"proof":"Scan","monitorsFinished":true}""",
            ending(DiagnosisState.Confirmed(oilFix, ms(6), FixProof.Scan, yes, monitorsFinished = true), OutcomeCopy.Sent("outcome-1")),
        )
        assertEquals(
            """"endedAt":6,$said,"proof":"Driver","scansStayClean":true}""",
            ending(DiagnosisState.Failed(oilFix, ms(6), emptySet(), FixProof.Driver, yes, scansStayClean = true), OutcomeCopy.FromOtherPhone),
        )
    }

    @Test
    fun theVersionThatMadeADiagnosisStaysOnThePhoneThatMadeIt() = runTest {
        val diagnoses = listOf(openDiagnosis, openDiagnosis.copy(appVersion = "0.9.0"))
        val (without, with) = diagnoses.map { jsonOf(bareCar.copy(diagnoses = listOf(it))) }
        assertEquals(without, with)
    }

    @Test
    fun aGarageThatNeverMetTheUserHasNoIntroducedPart() = runTest {
        assertEquals(emptyMap(), jsonOf(Garage()))
    }

    @Test
    fun aCarThatJoinedAnAccountCarIsNamedByTheAccountsId() = runTest {
        val joined = bareCar.copy(syncedAs = AccountCarId("theirs"), clears = listOf(clearThatCameBack))
        assertEquals(setOf(carKey("theirs"), carKey("theirs", "clear", "1700000200000")), jsonOf(joined).keys)
    }

    @Test
    fun onlyThePartsOfACarHaveAnOwner() {
        val synced = SyncedPhone().synced
        assertEquals(carKey("civic"), synced.ownerOf(carKey("civic", "scan", "5")))
        assertEquals(carKey("civic"), synced.ownerOf(carKey("civic", "somethingNew")))
        assertEquals(null, synced.ownerOf(carKey("civic")))
        assertEquals(null, synced.ownerOf(partKey("introduced")))
        assertEquals(null, synced.ownerOf(partKey("somethingNew", "a", "b")))
    }

    @Test
    fun theIdsOfAJoinedCarTranslateBothWays() {
        val garage = Garage(listOf(bareCar.copy(syncedAs = AccountCarId("theirs")), wholeCivic))
        assertEquals(AccountCarId("theirs"), garage.accountIdOf(CarId("bare")))
        assertEquals(CarId("bare"), garage.carSyncedAs(AccountCarId("theirs")))
        assertEquals(AccountCarId("civic"), garage.accountIdOf(CarId("civic")))
        assertEquals(CarId("civic"), garage.carSyncedAs(AccountCarId("civic")))
        assertEquals(null, garage.accountIdOf(CarId("theirs")))
        assertEquals(null, garage.carSyncedAs(AccountCarId("bare")))
    }
}
