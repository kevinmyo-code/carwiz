package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.OdometerReadings
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.sync.PartKey
import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

private const val OIL = """{"item":"OilChange","source":"Call","doneOn":"2026-03-20","miles":58000,"cost":4999,"doneBy":"Joe's \"Garage\"","note":"0W-20, é"}"""
private const val WIPERS = """{"description":"New wipers","source":"App","monthsAgo":2,"toldAt":1700000000123}"""

class PartJsonTest {
    private suspend fun jsonOf(garage: Garage): Map<PartKey, String> = SyncedPhone().holds(garage).parts().mapValues { it.value.toString() }

    private suspend fun jsonOf(car: SavedCar): Map<PartKey, String> = jsonOf(Garage(listOf(car)))

    @Test
    fun aChangeToTheTextOfAFullPartBreaksPhonesWithAnotherVersion() = runTest {
        val expected = mapOf(
            partKey("introduced") to "true",
            carKey("civic") to """{"name":"Dad's Civic","vin":"19XFC2F59GE000002"}""",
            carKey("civic", "details") to """{"told":{"make":"Honda","model":"Civic","year":2016,"liters":1.5,"cylinders":4,"engineCode":"L15B7",""" +
                """"induction":"Turbocharged","engineName":"Earth Dreams","fuel":"Gasoline","build":{"trim":"EX-T","series":"10th","body":"Sedan",""" +
                """"drive":"FrontWheel","gearbox":"Cvt","speeds":7}},"notKnown":{"Odometer":1700000000001}}""",
            carKey("civic", "odometer") to
                """{"told":{"miles":58000,"at":1700000000000},"car":{"miles":12000,"at":1700000000123},"conflictConfirmed":true}""",
            carKey("civic", "upkeep") to """{"notKnown":{"BrakePads":1700000000002},"offeredAt":1700000000003,"intervals":{"OilChange":{"miles":3000,"months":3}}}""",
            carKey("civic", "entry", OIL) to OIL,
            carKey("civic", "entry", WIPERS) to WIPERS,
            carKey("civic", "entry", "$OIL#2") to OIL,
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
                """"state":"Failed","miles":58020,"fix":$WIPERS,"fixKind":"vacuum_leak","endedAt":1700900000000,"codesBack":["P0171"]}""",
            carKey("civic", "diagnosis", "1700000300000") to """{"call":1700000300000,"codes":["P0302"],"kinds":["ignition_coil"],"state":"Open"}""",
            carKey("bare") to """{"name":"New car"}""",
        )
        assertEquals(expected, jsonOf(wholeGarage))
    }

    @Test
    fun aChangeToTheTextOfAPartWithOneFieldBreaksPhonesWithAnotherVersion() = runTest {
        suspend fun part(name: String, car: SavedCar) = jsonOf(car).filterKeys { it.names.size > 2 }.also { assertEquals(setOf(carKey("bare", name)), it.keys) }.values.single()
        assertEquals("""{"told":{"make":"Honda"}}""", part("details", bareCar.copy(told = CarDetails.None.copy(make = "Honda"))))
        assertEquals("""{"notKnown":{"Fuel":5}}""", part("details", bareCar.copy(notKnown = mapOf(CriticalDetail.Fuel to ms(5)))))
        assertEquals("""{"told":{"miles":9,"at":5}}""", part("odometer", bareCar.copy(odometers = OdometerReadings.of(told(9, 5)))))
        assertEquals("""{"car":{"miles":9,"at":5}}""", part("odometer", bareCar.copy(odometers = OdometerReadings.of(carRead(9, 5)))))
        assertEquals("""{"offeredAt":5}""", part("upkeep", bareCar.copy(maintenance = MaintenanceLog(offeredAt = ms(5)))))
        val monthsOnly = mapOf(ServiceItem.BrakePads to ServiceInterval.of(null, 9)!!)
        assertEquals("""{"intervals":{"BrakePads":{"months":9}}}""", part("upkeep", bareCar.copy(maintenance = MaintenanceLog(intervals = monthsOnly))))
    }

    @Test
    fun aChangeToTheTextOfAClearOrADiagnosisWithNothingOptionalBreaksPhonesWithAnotherVersion() = runTest {
        val car = bareCar.copy(
            clears = listOf(CodeClear(ms(5), listOf(dtc("P0171")), ClearEnd.Cleared, null)),
            diagnoses = listOf(openDiagnosis.copy(state = DiagnosisState.Confirmed(oilFix, ms(6), OutcomeCopy.Sent))),
        )
        assertEquals("""{"at":5,"before":["P0171"],"end":"Cleared"}""", jsonOf(car)[carKey("bare", "clear", "5")])
        assertEquals(
            """{"call":1700000300000,"codes":["P0302"],"kinds":["ignition_coil"],"state":"Confirmed","fix":$WIPERS,"fixKind":"vacuum_leak","endedAt":6}""",
            jsonOf(car)[carKey("bare", "diagnosis", "1700000300000")],
        )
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
