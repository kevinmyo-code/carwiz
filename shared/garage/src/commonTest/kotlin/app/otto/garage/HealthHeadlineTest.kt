package app.otto.garage

import app.otto.obd.BmwCode
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaultService
import app.otto.obd.BmwFaults
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HealthHeadlineTest {
    private val stored = carScan(stored = codes("P0171"))
    private val bmwFault = Reading.Read(BmwFaults.Read(BmwFaultService.Kwp2000, listOf(BmwFault(BmwCode.parse("2A82")!!, 0x24))))
    private val stillChecking = readiness(false, Monitor.Misfire to MonitorState.Incomplete, Monitor.Catalyst to MonitorState.Incomplete)

    private fun of(vararg scans: Scan, clears: List<CodeClear> = emptyList()): Pair<HealthHeadline, HealthNote> =
        healthCar(*scans, clears = clears).timeline().let { it.headline to it.note }

    @Test
    fun noCodesCountsFromTheFirstScanOfTheCleanRun() {
        val clean = of(scanOn("2026-11-10", stored), scanOn("2026-11-21"), scanOn("2026-12-08"), scanOn("2026-12-20"))
        assertEquals(HealthHeadline.NoCodesSince(noon("2026-11-21")) to HealthNote.AllClear(noon("2026-12-20")), clean)
    }

    @Test
    fun aScanThatMissedPendingCodesStartsTheCleanRunAgain() {
        val clean = of(scanOn("2026-11-21"), scanOn("2026-12-08", carScan(pending = Reading.NotRead.TimedOut)), scanOn("2026-12-20"))
        assertEquals(HealthHeadline.NoCodesSince(noon("2026-12-20")), clean.first)
    }

    @Test
    fun aClearBetweenTwoCleanScansStartsTheCleanRunAgain() {
        val clears = listOf(clearOn("2026-12-10", "P0171"))
        assertEquals(HealthHeadline.NoCodesSince(noon("2026-12-20")), of(scanOn("2026-11-21"), scanOn("2026-12-20"), clears = clears).first)
        assertEquals(HealthHeadline.NoCodesSince(noon("2026-12-10")), of(scanOn("2026-11-21"), clears = clears).first)
    }

    @Test
    fun aClearNoOneConfirmedLeavesTheAnswerOpen() {
        val clears = listOf(clearOn("2026-12-10", "P0171", end = ClearEnd.Unconfirmed))
        assertEquals(HealthHeadline.Incomplete to HealthNote.Cleared(noon("2026-12-10"), confirmed = false), of(scanOn("2026-11-21"), clears = clears))
    }

    @Test
    fun monitorsStillRunningAreNotAllClear() {
        val checking = of(scanOn("2026-12-20", carScan(readiness = stillChecking)))
        assertEquals(HealthHeadline.NoCodesSince(noon("2026-12-20")) to HealthNote.StillChecking(noon("2026-12-20"), MonitorCount(0, 2)), checking)
    }

    @Test
    fun aCarThatListsNoMonitorsHasNoCodesButIsNotAllClear() {
        val none = of(scanOn("2026-12-20", carScan(readiness = readiness())))
        assertEquals(HealthHeadline.NoCodesSince(noon("2026-12-20")) to HealthNote.NoMonitors(noon("2026-12-20")), none)
    }

    @Test
    fun codesOnCountFromTheStartOfTheOldestSpanThatIsStillOn() {
        val on = of(
            scanOn("2026-07-14", stored),
            scanOn("2026-07-25"),
            scanOn("2026-08-16", stored),
            scanOn("2026-09-05", carScan(stored = codes("P0171"), pending = codes("P0456"))),
        )
        assertEquals(HealthHeadline.CodesOnSince(2, noon("2026-08-16")) to HealthNote.CodesFound(noon("2026-09-05")), on)
    }

    @Test
    fun aBmwFaultCountsAndHasNoLaneAndNoDate() {
        val car = healthCar(scanOn("2026-12-20", carScan().copy(bmwEngine = bmwFault))).timeline()
        assertEquals(HealthHeadline.CodesOnSince(1, since = null), car.headline)
        assertTrue(car.codes.isEmpty())
    }

    @Test
    fun anEngineLightWithNoCodeSaysWhetherTheCodesWereRead() {
        val lit = readiness(engineLight = true)
        assertEquals(HealthHeadline.EngineLightOnly to HealthNote.EngineLightNoCodes(noon("2026-12-20")), of(scanOn("2026-12-20", carScan(readiness = lit))))
        val unread = carScan(stored = Reading.NotRead.TimedOut, readiness = lit)
        assertEquals(HealthHeadline.EngineLightOnly to HealthNote.NotAllRead(noon("2026-12-20")), of(scanOn("2026-12-20", unread)))
    }

    @Test
    fun aLastScanThatReadTooLittleIsIncomplete() {
        val unread = of(scanOn("2026-12-01"), scanOn("2026-12-20", carScan(pending = Reading.NotRead.TimedOut)))
        assertEquals(HealthHeadline.Incomplete to HealthNote.NotAllRead(noon("2026-12-20")), unread)
    }
}
