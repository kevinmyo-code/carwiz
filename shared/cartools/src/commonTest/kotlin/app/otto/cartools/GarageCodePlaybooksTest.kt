package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.playbook.TrimFinding
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.voice.Amount
import app.otto.voice.BankVerdict
import app.otto.voice.GuidedTest
import app.otto.voice.NamedAmount
import app.otto.voice.PlaybookLookup
import app.otto.voice.TestRun
import app.otto.voice.TestStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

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

    private fun lookUp(code: String, live: CallLive = CallLive.Off, units: Units = Units.UsCustomary, car: CarDetails = CarDetails.None) =
        GarageCodePlaybooks({ car }, { live }, units).lookUp(code)

    private fun test(lookup: PlaybookLookup): GuidedTest = checkNotNull((lookup as PlaybookLookup.Found).playbook.test)

    @Test
    fun aSpokenCodeFindsItsPlaybookWithItsMeaningAndItsPartnerCode() {
        val found = (lookUp("p 0171") as PlaybookLookup.Found).playbook
        assertEquals("P0171" to "System Too Lean Bank 1", found.code to found.meaning)
        assertEquals(listOf("P0174"), found.alsoCovers)
        assertEquals(GuidedTest("fuel trims at idle and at a parked rpm hold", trimSteps, TestRun.CannotRun("the adapter is not connected")), found.test)
    }

    @Test
    fun theWarmUpStepIsInTheUsersUnits() {
        assertEquals(TestStep.WarmUp(Amount(70.0, "°C", 0)), test(lookUp("P0171", units = Units.Metric)).steps.first())
    }

    @Test
    fun aVacuumLeakDriveGivesTheGaragesVerdictInPercent() {
        val drive = live(parked(15, 750.0, 18.0) + parked(15, 2_500.0, 3.0))
        val expected = BankVerdict(
            1,
            TrimFinding.VacuumLeak.said,
            listOf(NamedAmount("total fuel trim at idle", Amount(18.0, "%", 1, signed = true)), NamedAmount("total fuel trim at the rpm hold", Amount(3.0, "%", 1, signed = true))),
        )
        assertEquals(TestRun.Verdict(listOf(expected)), test(lookUp("P0171", drive)).outcome)
    }

    @Test
    fun aColdEngineSaysItsCoolantInTheUsersUnits() {
        assertEquals(TestRun.NotWarm(Amount(104.0, "°F", 0), fahrenheit), test(lookUp("P0172", live(parked(15, 750.0, 0.0, coolant = 40.0)))).outcome)
    }

    @Test
    fun aMissingValueIsNamedAsTheCarNamesIt() {
        val noSpeed = live(parked(15, 750.0, 0.0).map { it - LivePid.VehicleSpeed })
        assertEquals(TestRun.CannotRun("this car does not report vehicle speed"), test(lookUp("P0171", noSpeed)).outcome)
    }

    @Test
    fun aCarWithoutNarrowbandSensorsSaysTheCatalystTestCannotRunAndWhy() {
        val outcome = test(lookUp("P0430", live(parked(30, 2_000.0, 0.0), OxygenSensorLayout.TwoBanksOfFour))).outcome
        assertTrue(outcome is TestRun.CannotRun && "wideband front sensor" in outcome.reason, outcome.toString())
    }

    @Test
    fun aCodeWithoutAPlaybookAndWordsThatAreNoCodeSaySo() {
        assertEquals(PlaybookLookup.NoPlaybook("P0300"), lookUp("P0300"))
        assertEquals(PlaybookLookup.NotACode("the lean one"), lookUp("the lean one"))
    }

    @Test
    fun theCarOnTheCallGetsItsMakersBulletinForTheCodeWithItsSource() {
        val truck = CarDetails("FORD", "F-150", 2021, Engine.Combustion(3.5, 6, induction = Induction.Turbocharged), Fuel.Gasoline)
        val bulletin = (lookUp("P0430", car = truck) as PlaybookLookup.Found).playbook.bulletins.single()
        assertTrue("software" in bulletin.finding, bulletin.finding)
        assertEquals("Ford TSB 21-2087, NHTSA manufacturer communication 10189792", bulletin.source)
        assertEquals(emptyList(), (lookUp("P0171", car = truck) as PlaybookLookup.Found).playbook.bulletins)
    }
}
