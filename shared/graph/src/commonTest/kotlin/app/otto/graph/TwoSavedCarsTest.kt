package app.otto.graph

import app.otto.garage.DriveAlert
import app.otto.garage.HotCar
import app.otto.garage.Scan
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class TwoSavedCarsTest {
    private val accord = CarId("accord")
    private val gti = CarId("gti")
    private val accordVin = Vin.parse("19XFC2F59GE000002")!!
    private val gtiVin = Vin.parse("2T1BURHE0JC000001")!!
    private val frameValues = "020000" to "42000058180000"
    private val accordsCar = FakeCar(accordVin, "03" to "43010301", "0105" to "41059C", "010C" to "410C0BB8", "010D" to "410D00", frameValues, "020200" to "4202000301", "020500" to "4205009B")
    private val gtisCar = FakeCar(gtiVin, "03" to "43010420", "0105" to "41057B", "010C" to "410C0BB8", "010D" to "410D00", frameValues, "020200" to "4202000420", "020500" to "4205007A")
    private val gtisOldScan = Scan(
        Clock.System.now() - 12.days,
        CarScan(Reading.Read(gtiVin), Reading.Read(listOf(DtcCode.parse("P0420")!!)), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.NotRead.NoData, null),
    )

    private suspend fun TestScope.onACall(pluggedInto: FakeCar, picked: CarId = gti, gtisScans: List<Scan> = listOf(gtisOldScan)): CallPhone {
        val phone = CallPhone(this, pluggedInto)
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(accord, "Accord", accordVin).add(gti, "GTI", gtiVin, gtisScans).select(picked) }
        phone.connect()
        phone.call()
        return phone
    }

    @Test
    fun aCallAboutOneCarHearsThatTheAdapterIsInTheOther() = runTest {
        val asked = onACall(pluggedInto = accordsCar).ask("How hot is the engine right now, and is anything wrong with it?")
        assertContains(asked.facts, "it is plugged into another car from the garage, the Accord")
        assertContains(asked.facts, "Trouble codes in the last scan: P0420")
        assertContains(asked.live.text, "another car from the garage, the Accord")
        assertFalse("116" in asked.live.text, asked.live.text)
        assertContains(asked.tools, OttoTool.ConnectAdapter)
    }

    @Test
    fun whatTheAdapterReadsFromTheOtherCarIsHeldBack() = runTest {
        val phone = onACall(pluggedInto = accordsCar)
        val summary = phone.toolAnswer(OttoTool.SummarizeLiveData, "seconds" to "60")
        val frame = phone.toolAnswer(OttoTool.ReadFreezeFrame)
        val tests = phone.toolAnswer(OttoTool.ReadMonitorTests)
        listOf(summary, frame, tests).forEach { assertContains(it, "another car from the garage, the Accord") }
        assertFalse("116" in summary, summary)
        assertFalse("P0301" in frame, frame)
    }

    @Test
    fun aPlaybookGivesItsCausesAndSaysWhyItsTestCannotRun() = runTest {
        val playbook = onACall(pluggedInto = accordsCar).toolAnswer(OttoTool.CodePlaybook, "code" to "P0420")
        assertContains(playbook, "Likely causes, most likely first:")
        assertContains(playbook, "the adapter is plugged into another car from the garage, the Accord")
    }

    @Test
    fun connectingNamesTheCarItReadAndMovesTheCallToIt() = runTest {
        val phone = onACall(pluggedInto = accordsCar, gtisScans = emptyList())
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "this call is now about the Accord")
        assertEquals(accord, phone.graph.garage.load().ownCar)
        val asked = phone.ask("How hot is it?")
        assertContains(asked.live.text, "116")
        assertFalse("another car" in asked.facts, asked.facts)
    }

    @Test
    fun movingTheAdapterToTheCarOfTheCallGivesThatCarsReadingsAndNoneOfTheOthers() = runTest {
        val phone = onACall(pluggedInto = accordsCar)
        phone.moveDongleTo(gtisCar)
        val asked = phone.ask("How hot is it now?")
        assertFalse("another car" in asked.facts, asked.facts)
        assertContains(asked.live.text, "coolant temperature: normal, 83")
        val summary = phone.toolAnswer(OttoTool.SummarizeLiveData, "seconds" to "300")
        assertFalse("116" in summary, summary)
        assertContains(phone.toolAnswer(OttoTool.ReadFreezeFrame), "Freeze frame saved when P0420 set")
    }

    @Test
    fun aCallAboutTheCarTheAdapterIsInGetsItsReadings() = runTest {
        val asked = onACall(pluggedInto = accordsCar, picked = accord).ask("How hot is it?")
        assertContains(asked.live.text, "116")
        assertFalse("another car" in asked.facts, asked.facts)
    }

    @Test
    fun aCarThatIsNotInTheGarageIsAnotherCarWithNoName() = runTest {
        val stranger = FakeCar(Vin.parse("1HGCM82633A004352")!!, "0105" to "41059C")
        val asked = onACall(pluggedInto = stranger).ask("How hot is it?")
        assertContains(asked.facts, "it is plugged into another car: the VIN it read matches no car in the garage")
        assertContains(asked.facts, "Trouble codes in the last scan: P0420")
        assertFalse("116" in asked.live.text, asked.live.text)
    }

    @Test
    fun aNewCodesMeaningIsLookedUpForTheMakeOfTheCarTheAdapterIsIn() = runTest {
        val phone = CallPhone(this, accordsCar.apply { says("03" to "4300", "0105" to "41057B", "010D" to "410D3C") })
        phone.graph.garage.load()
        phone.graph.garage.update {
            it.add(accord, "Accord", accordVin).add(gti, "GTI", gtiVin)
                .tell(accord, CarDetails.None.copy(make = "HONDA")).tell(gti, CarDetails.None.copy(make = "VOLKSWAGEN"))
        }
        val posted = mutableListOf<Pair<DriveAlert, String?>>()
        backgroundScope.launch { phone.graph.driveAlerts { alert, car, _ -> posted += alert to car?.make }.run() }
        phone.connect()
        advanceTimeBy(2.minutes)
        accordsCar.says("03" to "43010301")
        advanceTimeBy(3.minutes)
        assertEquals(listOf<String?>("HONDA"), posted.filter { it.first is DriveAlert.NewCodes }.map { it.second })
    }

    @Test
    fun theCarThatRunsHotIsTheOneTheAdapterIsInAndNotThePickedOne() = runTest {
        val phone = CallPhone(this, accordsCar.apply { says("0105" to "41057B", "010D" to "410D3C") })
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(accord, "Accord", accordVin).add(gti, "GTI", gtiVin).select(gti) }
        phone.connect()
        advanceTimeBy(1.minutes)
        assertEquals(null, phone.graph.carWatch.hotCar.first())
        accordsCar.says("0105" to "41059C")
        advanceTimeBy(1.minutes)
        assertEquals(HotCar(accord, 116.0), phone.graph.carWatch.hotCar.first())
    }
}
