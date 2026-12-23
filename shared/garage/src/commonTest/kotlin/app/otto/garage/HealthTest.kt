package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.BmwCode
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaultService
import app.otto.obd.BmwFaults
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

    private fun monitorsReady(ready: Int, of: Int) = readiness(
        false,
        *Monitor.entries.take(of).mapIndexed { at, monitor -> monitor to if (at < ready) MonitorState.Complete else MonitorState.Incomplete }.toTypedArray(),
    )

    @Test
    fun aCleanReadIsNotClearWhileTheCarIsStillCheckingItself() {
        val justCleared = car(scan(10, carScan(stored = codes("P0420"))), scan(20, carScan(readiness = monitorsReady(3, of = 7))))
        assertEquals(Health.StillChecking(at(20), MonitorCount(complete = 3, supported = 7)), justCleared.health())
        assertEquals(Health.StillChecking(at(20), MonitorCount(complete = 5, supported = 7)), car(scan(20, carScan(readiness = monitorsReady(5, of = 7)))).health())
    }

    @Test
    fun oneMonitorNotReadyIsStillClear() {
        for (ready in 6..7) assertEquals(Health.Clear(at(20)), car(scan(20, carScan(readiness = monitorsReady(ready, of = 7)))).health())
    }

    @Test
    fun aCarThatListsNoMonitorsIsNotCalledClear() {
        assertEquals(Health.NoMonitors(at(20)), car(scan(20, carScan(readiness = monitorsReady(0, of = 0)))).health())
        assertEquals(Health.Trouble(at(20), engineLightOn = false, activeCodes = 1), car(scan(20, carScan(stored = codes("P0420"), readiness = monitorsReady(0, of = 0)))).health())
    }

    @Test
    fun codesOrTheEngineLightAreTrouble() {
        val reads = carScan(stored = codes("P0420"), pending = codes("P0171", "P0420"), readiness = readiness(engineLight = true))
        assertEquals(Health.Trouble(at(10), engineLightOn = true, activeCodes = 2), car(scan(10, reads)).health())
    }

    @Test
    fun bmwEngineCodesAreTroubleAndCountWithTheGenericCodes() {
        val bmw = BmwFaults.Read(BmwFaultService.Uds, listOf(BmwFault(checkNotNull(BmwCode.parse("130108")), status = 0x08)))
        val reads = carScan(stored = codes("P0011")).copy(bmwEngine = Reading.Read(bmw))
        assertEquals(Health.Trouble(at(10), engineLightOn = false, activeCodes = 2), car(scan(10, reads)).health())
        assertEquals(Health.Trouble(at(10), engineLightOn = false, activeCodes = 1), car(scan(10, carScan().copy(bmwEngine = Reading.Read(bmw)))).health())
    }

    @Test
    fun aFailedBmwEngineReadLeavesACleanScanClear() {
        assertEquals(Health.Clear(at(10)), car(scan(10, carScan().copy(bmwEngine = Reading.Read(BmwFaults.DmeSilent)))).health())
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
