package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthTest {
    private fun car(vararg scans: Scan) = SavedCar(CarId("car"), "Car", null, scans.toList())

    @Test
    fun carNeverScannedSaysSo() {
        assertEquals(Health.NotScanned, car().health())
    }

    @Test
    fun cleanReadsAreClearEvenWhenAnOlderCarHasNoPermanentCodes() {
        val reads = carScan(permanent = Reading.NotRead.NoData)
        assertEquals(Health.Clear(at(20)), car(scan(10, carScan(stored = codes("P0420"))), scan(20, reads)).health())
    }

    @Test
    fun codesOrTheEngineLightAreTrouble() {
        val reads = carScan(stored = codes("P0420"), pending = codes("P0171", "P0420"), readiness = readiness(engineLight = true))
        assertEquals(Health.Trouble(at(10), engineLightOn = true, activeCodes = 2), car(scan(10, reads)).health())
    }

    @Test
    fun aFailedCodeReadIsNeverClear() {
        val reads = carScan(pending = Reading.NotRead.TimedOut)
        assertEquals(Health.Incomplete(at(10)), car(scan(10, reads)).health())
    }

    @Test
    fun aFailedReadinessReadIsNeverClear() {
        assertEquals(Health.Incomplete(at(10)), car(scan(10, carScan(readiness = Reading.NotRead.Garbled))).health())
    }

    @Test
    fun activeCodesJoinEveryKindACodeWasReadAs() {
        val reads = carScan(stored = codes("P0420"), pending = codes("P0171"), permanent = codes("P0420"))
        assertEquals(
            listOf(
                ActiveCode(DtcCode.parse("P0420")!!, setOf(CodeKind.Stored, CodeKind.Permanent)),
                ActiveCode(DtcCode.parse("P0171")!!, setOf(CodeKind.Pending)),
            ),
            reads.activeCodes(),
        )
    }

    @Test
    fun historyListsEachCodeWithWhenItWasFirstAndLastSeenNewestFirst() {
        val history = car(
            scan(10, carScan(stored = codes("P0442"))),
            scan(20, carScan(stored = codes("P0442", "P0420"))),
            scan(30, carScan(stored = codes("P0420"))),
            scan(40, carScan(stored = Reading.NotRead.TimedOut)),
        ).codeHistory()
        assertEquals(
            listOf(
                CodeSighting(DtcCode.parse("P0420")!!, firstSeen = at(20), lastSeen = at(30)),
                CodeSighting(DtcCode.parse("P0442")!!, firstSeen = at(10), lastSeen = at(20)),
            ),
            history,
        )
    }

    @Test
    fun monitorsCountTheCompleteOnesOfThoseTheCarSupports() {
        val reads = readiness(
            false,
            Monitor.Misfire to MonitorState.Complete,
            Monitor.Catalyst to MonitorState.Complete,
            Monitor.EvaporativeSystem to MonitorState.Incomplete,
        )
        assertEquals(MonitorCount(complete = 2, supported = 3), (reads as Reading.Read).value.monitorCount())
    }
}
