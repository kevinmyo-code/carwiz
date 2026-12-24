package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.CallRead
import app.otto.garage.playbook.MisfireFinding
import app.otto.garage.playbook.Sensor
import app.otto.garage.playbook.SensorFinding
import app.otto.garage.playbook.SensorReading
import app.otto.garage.playbook.TrimFinding
import app.otto.obd.MonitorId
import app.otto.obd.MonitorTest
import app.otto.obd.MonitorTests
import app.otto.obd.TestId
import app.otto.obd.TestScale
import app.otto.obd.TestVerdict
import app.otto.model.CarDetails
import app.otto.model.CodeHistory
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.InLatestScan
import app.otto.model.Induction
import app.otto.model.MisfireSpot
import app.otto.model.ScanHistory
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.voice.Amount
import app.otto.voice.BankVerdict
import app.otto.voice.CarCode
import app.otto.voice.MeaningSource
import app.otto.voice.GuidedTest
import app.otto.voice.NamedAmount
import app.otto.voice.PlaybookLookup
import app.otto.voice.TestRun
import app.otto.voice.TestStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.test.runTest

class GarageCodePlaybooksTest {
    private val start = TestTimeSource().markNow()
    private val fahrenheit = Amount(158.0, "°F", 0)
    private val trimSteps = listOf(TestStep.WarmUp(fahrenheit), TestStep.Idle(1000, 10), TestStep.ParkedRev(2200, 2800, 10))

    private fun live(seconds: List<Map<LivePid, Double>>, layout: OxygenSensorLayout = OxygenSensorLayout.Unknown): CallLive {
        val supported = seconds.flatMap { it.keys }.toSet()
        val samples = supported.associateWith { pid ->
            seconds.mapIndexedNotNull { at, values -> values[pid]?.let { LiveSample(start + at.seconds, Reading.Read(it)) } }
        }
        return CallLive(LiveStatus.Sampling(supported), samples, layout)
    }

    private fun parked(seconds: Int, rpm: Double, totalTrim: Double, coolant: Double = 90.0): List<Map<LivePid, Double>> = List(seconds) {
        mapOf(
            LivePid.EngineSpeed to rpm,
            LivePid.VehicleSpeed to 0.0,
            LivePid.CoolantTemperature to coolant,
            LivePid.ShortTermFuelTrimBank1 to 0.0,
            LivePid.LongTermFuelTrimBank1 to totalTrim,
        )
    }

    private val freshAsks = mutableListOf<Boolean>()

    private suspend fun lookUp(code: String, live: CallLive = CallLive.Off, units: Units = Units.UsCustomary, tests: CallRead<MonitorTests> = CallRead.NoAdapter, car: CarDetails = CarDetails.None, history: ScanHistory<DtcCode>? = null, whyNotThisCar: String? = null) =
        GarageCodePlaybooks({ car }, { history }, { live }, { _, fresh -> tests.also { freshAsks += fresh } }, { units }, { whyNotThisCar }).lookUp(code)

    private fun test(lookup: PlaybookLookup): GuidedTest = checkNotNull((lookup as PlaybookLookup.Found).playbook.test)

    @Test
    fun aSpokenCodeFindsItsPlaybookWithItsMeaningAndItsPartnerCode() = runTest {
        val found = (lookUp("p 0171") as PlaybookLookup.Found).playbook
        assertEquals("P0171" to "System Too Lean Bank 1", found.code to found.meaning)
        assertEquals(listOf("P0174"), found.alsoCovers)
        assertEquals(GuidedTest("fuel trims at idle and at a parked rpm hold", trimSteps, TestRun.CannotRun("the adapter is not connected")), found.test)
    }

    @Test
    fun theWarmUpStepIsInTheUsersUnits() = runTest {
        assertEquals(TestStep.WarmUp(Amount(70.0, "°C", 0)), test(lookUp("P0171", units = Units.Metric)).steps.first())
    }

    @Test
    fun aVacuumLeakDriveGivesTheGaragesVerdictInPercent() = runTest {
        val drive = live((parked(15, 750.0, 18.0) + parked(15, 2_500.0, 3.0)).map { it + (LivePid.MassAirFlow to 4.0) })
        val expected = BankVerdict(
            1,
            TrimFinding.VacuumLeak.said,
            listOf(NamedAmount("total fuel trim at idle", Amount(18.0, "%", 1, signed = true)), NamedAmount("total fuel trim at the rpm hold", Amount(3.0, "%", 1, signed = true))),
        )
        assertEquals(TestRun.Verdict(listOf(expected)), test(lookUp("P0171", drive)).outcome)
    }

    @Test
    fun aColdEngineSaysItsCoolantInTheUsersUnits() = runTest {
        assertEquals(TestRun.NotWarm(Amount(104.0, "°F", 0), fahrenheit), test(lookUp("P0172", live(parked(15, 750.0, 0.0, coolant = 40.0)))).outcome)
    }

    @Test
    fun aMissingValueIsNamedAsTheCarNamesIt() = runTest {
        val noSpeed = live(parked(15, 750.0, 0.0).map { it - LivePid.VehicleSpeed })
        assertEquals(TestRun.CannotRun("this car does not report vehicle speed"), test(lookUp("P0171", noSpeed)).outcome)
    }

    @Test
    fun aCarWithoutAnOxygenSensorPairSaysTheCatalystTestCannotRunAndWhy() = runTest {
        val outcome = test(lookUp("P0430", live(parked(30, 2_000.0, 0.0), OxygenSensorLayout.TwoBanksOfFour))).outcome
        assertTrue(outcome is TestRun.CannotRun && "narrowband rear oxygen sensor" in outcome.reason, outcome.toString())
    }

    @Test
    fun aMisfireCodeCarriesTheCylinderItNamesEvenWithNoAdapter() = runTest {
        val found = (lookUp("P0302") as PlaybookLookup.Found).playbook
        assertEquals(MisfireSpot.One(2), found.misfire?.spot)
        assertNull((lookUp("P0171") as PlaybookLookup.Found).playbook.misfire)
    }

    @Test
    fun aMisfireCodeReadsTheCarsScanHistoryForAMove() = runTest {
        val scan = Instant.parse("2026-12-21T15:00:00Z")
        val history = ScanHistory(
            2,
            scan - 1.hours,
            scan,
            listOf(
                CodeHistory(DtcCode.parse("P0303")!!, scan, scan, cameBack = null, InLatestScan.Present),
                CodeHistory(DtcCode.parse("P0302")!!, scan - 1.hours, scan - 1.hours, cameBack = null, InLatestScan.NotPresent(scan, monitorsReset = true)),
            ),
            odometer = null,
        )
        assertEquals(MisfireSpot.Moved(2, 3), (lookUp("P0303", history = history) as PlaybookLookup.Found).playbook.misfire?.spot)
    }

    @Test
    fun aCodeWithoutAPlaybookAndWordsThatAreNoCodeSaySo() = runTest {
        assertEquals(PlaybookLookup.NoPlaybook(CarCode("P0500", "Vehicle Speed Sensor A Circuit")), lookUp("P0500"))
        assertEquals(PlaybookLookup.NotACode("the lean one"), lookUp("the lean one"))
    }

    @Test
    fun aMakerCodeWithoutAPlaybookIsMarkedMakerSpecificWithTheGroupItsNumberNames() = runTest {
        assertEquals(
            PlaybookLookup.NoPlaybook(CarCode("P1450", "Maker-specific code, not in the generic list, in the auxiliary emission controls group", source = MeaningSource.MakerUnknown)),
            lookUp("P1450"),
        )
        assertEquals(PlaybookLookup.NoPlaybook(CarCode("B1342", "Maker-specific code, not in the generic list", source = MeaningSource.MakerUnknown)), lookUp("B1342"))
    }

    @Test
    fun aMakerCodeOnTheCallsCarReadsTheTitleFromThatMakesList() = runTest {
        val truck = CarDetails("FORD", "F-150", 2021, Engine.Combustion(3.5, 6, induction = Induction.Turbocharged), Fuel.Gasoline)
        assertEquals(
            PlaybookLookup.NoPlaybook(CarCode("P1450", "Inability of Evaporative Emission Control System to Bleed Fuel Tank (Ford maker code, from a public list)", source = MeaningSource.MakerList)),
            lookUp("P1450", car = truck),
        )
    }

    @Test
    fun aJeepsEngineColdTooLongCodeGetsTheThermostatTestAndAFordWithTheSameNumberGetsNoPlaybook() = runTest {
        val cherokee = CarDetails("JEEP", "Cherokee", 1998, Engine.Combustion(4.0, 6), Fuel.Gasoline)
        val found = (lookUp("P1281", car = cherokee) as PlaybookLookup.Found).playbook
        assertEquals("Engine Operating Temp Below Acceptable Range (Chrysler maker code, from a public list)", found.meaning)
        assertEquals("thermostat, from the coolant temperature on a steady drive", found.test?.name)
        val truck = CarDetails("FORD", "F-150", 2021, Engine.Combustion(3.5, 6, induction = Induction.Turbocharged), Fuel.Gasoline)
        assertTrue(lookUp("P1281", car = truck) is PlaybookLookup.NoPlaybook)
        assertTrue(lookUp("P1281") is PlaybookLookup.NoPlaybook)
    }

    @Test
    fun aJeepsFuelPumpRelayCodeGetsAPlaybookWithNoLiveTest() = runTest {
        val cherokee = CarDetails("JEEP", "Cherokee", 1998, Engine.Combustion(4.0, 6), Fuel.Gasoline)
        val found = (lookUp("P1282", car = cherokee) as PlaybookLookup.Found).playbook
        assertEquals(null, found.test)
        assertTrue(found.causes.any { "fuel pump relay" in it }, found.causes.toString())
    }

    @Test
    fun theCarOnTheCallGetsItsMakersBulletinForTheCodeWithItsSource() = runTest {
        val truck = CarDetails("FORD", "F-150", 2021, Engine.Combustion(3.5, 6, induction = Induction.Turbocharged), Fuel.Gasoline)
        val bulletin = (lookUp("P0430", car = truck) as PlaybookLookup.Found).playbook.bulletins.single()
        assertTrue("software" in bulletin.finding, bulletin.finding)
        assertEquals("Ford TSB 21-2087, NHTSA manufacturer communication 10189792", bulletin.source)
        assertEquals(emptyList(), (lookUp("P0171", car = truck) as PlaybookLookup.Found).playbook.bulletins)
    }

    @Test
    fun aMisfireVerdictReadsTheMisfireCountsAgainAndNamesTheOneCylinder() = runTest {
        val counts = misfireCounts(mapOf(1 to 0, 2 to 0, 3 to 41, 4 to 2))
        val outcome = test(lookUp("P0303", live(parked(40, 700.0, 2.0)), tests = counts)).outcome
        val verdict = (outcome as TestRun.Verdict).banks.single()
        assertEquals(null to MisfireFinding.OneCylinder.said, verdict.bank to verdict.said)
        assertTrue(verdict.measured.any { it.name == "misfires this drive, cylinder 3" && it.amount.value == 41.0 }, verdict.toString())
        assertEquals(listOf(false, true), freshAsks)
    }

    @Test
    fun anAdapterInAnotherCarLeavesTheCausesAndTheFixButGivesNoVerdictAndNoCounts() = runTest {
        val counts = misfireCounts(mapOf(1 to 0, 2 to 0, 3 to 41, 4 to 2))
        val elsewhere = "the adapter is plugged into another car from the garage, the Accord, so it does not read this car"
        val found = (lookUp("P0302", live(parked(40, 700.0, 2.0)), tests = counts, whyNotThisCar = elsewhere) as PlaybookLookup.Found).playbook
        assertEquals(TestRun.CannotRun(elsewhere), found.test?.outcome)
        assertEquals(MisfireSpot.One(2) to null, found.misfire?.let { it.spot to it.counts })
        assertTrue(found.causes.isNotEmpty() && found.fix.isNotBlank(), found.toString())
    }

    @Test
    fun aMisfireTestBeforeTheIdleStepDoesNotReadTheCountsAgain() = runTest {
        val outcome = test(lookUp("P0300", live(parked(5, 700.0, 2.0)), tests = misfireCounts(mapOf(1 to 9)))).outcome
        assertTrue(outcome is TestRun.StepsLeft, outcome.toString())
        assertEquals(listOf(false), freshAsks)
    }

    @Test
    fun theThermostatTestAsksForADriveFirstAndASteadyCruiseInTheUsersUnits() = runTest {
        val steps = test(lookUp("P0128")).steps
        assertEquals(listOf(TestStep.DriveFirst(10), TestStep.Cruise(Amount(50.0 / 1.609344, "mph", 0), 60)), steps)
    }

    @Test
    fun theThermostatTestJudgesTheCoolantForTheMakeOnTheCall() = runTest {
        suspend fun said(make: String, coolant: Double): String {
            val cruise = List(70) {
                mapOf(LivePid.EngineSpeed to 2_000.0, LivePid.VehicleSpeed to 90.0, LivePid.CoolantTemperature to coolant)
            }
            val car = CarDetails(make, null, null, null, null)
            return (test(lookUp("P0128", live(cruise), car = car)).outcome as TestRun.Verdict).banks.single().said
        }
        assertTrue("so the thermostat closes now" in said("Honda", 81.0), said("Honda", 81.0))
        assertTrue("stays below 78 °C (172 °F)" in said("BMW", 77.0), said("BMW", 77.0))
        assertTrue("most BMW thermostats start to open at 89 to 95 °C (192 to 203 °F)" in said("BMW", 77.0), said("BMW", 77.0))
    }

    @Test
    fun aCoolantSensorAtTheBottomOfItsScaleNeedsNoWarmUpAndReadsAsAnOpenCircuit() = runTest {
        val found = test(lookUp("P0118", live(parked(15, 750.0, 0.0, coolant = -40.0))))
        assertEquals("coolant temperature sensor, from its live reading while parked, warm or cold", found.name)
        assertEquals(listOf(TestStep.Idle(1500, 10)), found.steps)
        val verdict = (found.outcome as TestRun.Verdict).banks.single()
        assertEquals(SensorFinding(Sensor.CoolantTemperature, SensorReading.PinnedLow).said, verdict.said)
        assertEquals(NamedAmount("lowest coolant temperature", Amount(-40.0, "°F", 0)), verdict.measured.first())
    }

    @Test
    fun anOxygenSensorTheCarDoesNotReportAsNarrowbandSaysItMayBeWideband() = runTest {
        val outcome = test(lookUp("P0133", live(parked(30, 2_000.0, 0.0), OxygenSensorLayout.TwoBanksOfFour))).outcome
        assertTrue(outcome is TestRun.CannotRun && "bank 1 sensor 1 as a narrowband" in outcome.reason && "wideband" in outcome.reason, outcome.toString())
    }

    private fun misfireCounts(thisDrive: Map<Int, Int>): CallRead<MonitorTests> = CallRead.Done(
        Reading.Read(
            MonitorTests.Results(
                thisDrive.entries.associate { (cylinder, count) ->
                    val monitor = MonitorId(0xA1 + cylinder)
                    monitor to Reading.Read(listOf(MonitorTest(monitor, TestId(0x0C), TestScale.Unknown(0x24), count.toDouble(), null, null, TestVerdict.PassedWithNoLimit)))
                },
            ),
        ),
    )
}
