package app.otto.garage

import app.otto.model.CarId
import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSpan
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class ScanHistoryTest {
    private val day = 1.days.inWholeSeconds

    private fun car(vararg scans: Scan) = SavedCar(CarId("car"), "Car", corollaVin, scans.toList())

    private fun code(text: String) = DtcCode.parse(text)!!

    private fun history(vararg scans: Scan) = car(*scans).scanHistory()!!

    private fun historyOf(text: String, vararg scans: Scan): CodeHistory<DtcCode> = history(*scans).codes.single { it.code == code(text) }

    @Test
    fun aCarWithNoScanHasNoHistory() {
        assertNull(car().scanHistory())
    }

    @Test
    fun aSingleScanSeesEachCodeForTheFirstTimeAndPresentNow() {
        val history = history(scan(10, carScan(stored = codes("P0420"))))
        assertEquals(1, history.scans)
        assertEquals(listOf(CodeHistory(code("P0420"), at(10), at(10), cameBack = null, InLatestScan.Present)), history.codes)
        assertNull(history.odometer)
    }

    @Test
    fun aCodeSeenInEveryScanWasNeverCleared() {
        val history = historyOf("P0420", scan(10, carScan(stored = codes("P0420"))), scan(20, carScan(pending = codes("P0420"))))
        assertEquals(CodeHistory(code("P0420"), firstSeen = at(10), lastSeen = at(20), cameBack = null, InLatestScan.Present), history)
    }

    @Test
    fun aCodeMissingFromALaterScanIsNotPresentSinceThatScan() {
        val history = historyOf(
            "P0442",
            scan(10, carScan(stored = codes("P0442"))),
            scan(20, carScan(stored = codes("P0442"))),
            scan(30, carScan()),
            scan(40, carScan()),
        )
        assertEquals(CodeHistory(code("P0442"), at(10), lastSeen = at(20), cameBack = null, InLatestScan.NotPresent(since = at(30), monitorsReset = false)), history)
    }

    @Test
    fun aScanThatFailedToReadTheKindACodeWasSeenAsDoesNotClearIt() {
        val history = historyOf(
            "P0442",
            scan(10, carScan(stored = codes("P0442"))),
            scan(20, carScan(stored = Reading.NotRead.TimedOut)),
        )
        assertEquals(InLatestScan.NotChecked, history.latest)
    }

    @Test
    fun aStoredCodeClearsWhenStoredCodesWereReadThoughOtherKindsWereNot() {
        val history = historyOf(
            "P0442",
            scan(10, carScan(stored = codes("P0442"), permanent = Reading.NotRead.NoData)),
            scan(20, carScan(pending = Reading.NotRead.NoData, permanent = Reading.NotRead.NoData)),
        )
        assertEquals(InLatestScan.NotPresent(since = at(20), monitorsReset = false), history.latest)
    }

    @Test
    fun aPermanentCodeIsNotClearedByAScanThatFailedToReadPermanentCodes() {
        val history = historyOf(
            "P0420",
            scan(10, carScan(permanent = codes("P0420"))),
            scan(20, carScan(permanent = Reading.NotRead.NoData)),
        )
        assertEquals(InLatestScan.NotChecked, history.latest)
    }

    @Test
    fun aPermanentCodeSeenAgainAfterAnUncheckedScanDidNotComeBack() {
        val history = historyOf(
            "P0420",
            scan(10, carScan(permanent = codes("P0420"))),
            scan(20, carScan(permanent = Reading.NotRead.TimedOut)),
            scan(30, carScan(permanent = codes("P0420"))),
        )
        assertEquals(CodeHistory(code("P0420"), at(10), lastSeen = at(30), cameBack = null, InLatestScan.Present), history)
    }

    @Test
    fun aCodeSeenAsTwoKindsClearsOnlyOnceBothKindsWereRead() {
        val scans = arrayOf(
            scan(10, carScan(stored = codes("P0420"), permanent = codes("P0420"))),
            scan(20, carScan(permanent = Reading.NotRead.NoData)),
        )
        assertEquals(InLatestScan.NotChecked, historyOf("P0420", *scans).latest)
        assertEquals(InLatestScan.NotPresent(since = at(30), monitorsReset = false), historyOf("P0420", *scans, scan(30, carScan())).latest)
    }

    @Test
    fun aPendingCodeIsNotCheckedByAScanThatReadOnlyStoredCodes() {
        val history = historyOf(
            "P0171",
            scan(10, carScan(pending = codes("P0171"))),
            scan(20, carScan(pending = Reading.NotRead.TimedOut)),
        )
        assertEquals(InLatestScan.NotChecked, history.latest)
    }

    @Test
    fun aCodeThatCameBackIsPresentAgainAndSaysWhen() {
        val history = historyOf(
            "P0300",
            scan(10, carScan(stored = codes("P0300"))),
            scan(20, carScan()),
            scan(30, carScan(stored = codes("P0300"))),
        )
        assertEquals(CodeHistory(code("P0300"), at(10), lastSeen = at(30), cameBack = at(30), InLatestScan.Present), history)
    }

    @Test
    fun aCodeThatCameBackAndWentAgainKeepsWhenItCameBack() {
        val history = historyOf(
            "P0300",
            scan(10, carScan(stored = codes("P0300"))),
            scan(20, carScan()),
            scan(30, carScan(stored = codes("P0300"))),
            scan(40, carScan()),
        )
        assertEquals(CodeHistory(code("P0300"), at(10), at(30), cameBack = at(30), InLatestScan.NotPresent(since = at(40), monitorsReset = false)), history)
    }

    @Test
    fun aCodeGoneAfterFewerMonitorsCompleteWentWithAMonitorReset() {
        val complete = readiness(false, Monitor.Misfire to MonitorState.Complete, Monitor.Catalyst to MonitorState.Complete)
        val reset = readiness(false, Monitor.Misfire to MonitorState.Incomplete, Monitor.Catalyst to MonitorState.Incomplete)
        val history = historyOf("P0420", scan(10, carScan(stored = codes("P0420"), readiness = complete)), scan(20, carScan(readiness = reset)))
        assertEquals(InLatestScan.NotPresent(since = at(20), monitorsReset = true), history.latest)
    }

    @Test
    fun aCodeGoneWithoutAMonitorCountDropWentWithNoReset() {
        val complete = readiness(false, Monitor.Misfire to MonitorState.Complete)
        val gone = { after: Reading<Readiness> ->
            historyOf("P0420", scan(10, carScan(stored = codes("P0420"), readiness = complete)), scan(20, carScan(readiness = after))).latest
        }
        assertEquals(InLatestScan.NotPresent(since = at(20), monitorsReset = false), gone(complete))
        assertEquals(InLatestScan.NotPresent(since = at(20), monitorsReset = false), gone(Reading.NotRead.TimedOut))
    }

    @Test
    fun codesAreNewestSeenFirst() {
        val history = history(
            scan(10, carScan(stored = codes("P0442"))),
            scan(20, carScan(stored = codes("P0442", "P0420"))),
            scan(30, carScan(stored = codes("P0420"))),
        )
        assertEquals(listOf(code("P0420"), code("P0442")), history.codes.map { it.code })
    }

    @Test
    fun theOdometerSpanRunsFromTheFirstToTheLastScanThatReadIt() {
        val history = history(
            scan(0, carScan(corollaVin, odometer = kilometres(64_373.76))),
            scan(10 * day, carScan(corollaVin, odometer = null)),
            scan(20 * day, carScan(corollaVin, odometer = Reading.NotRead.TimedOut)),
            scan(40 * day, carScan(corollaVin, odometer = kilometres(66_304.97))),
        )
        val span = history.odometer!!
        assertEquals(4, history.scans)
        assertEquals(OdometerSpan(carMiles(40_000, at(0)), carMiles(41_200, at(40 * day))), span)
        assertEquals(Miles(1_200), span.driven)
        assertEquals(40.days, span.span)
    }

    @Test
    fun theOdometerSpanEndsAtACarReadingNewerThanTheLastScan() {
        val scans = listOf(scan(0, carScan(corollaVin, odometer = kilometres(64_373.76))), scan(day, carScan(corollaVin)))
        val later = car().copy(scans = scans, odometers = OdometerReadings.of(carMiles(40_500, at(9 * day))))
        assertEquals(OdometerSpan(carMiles(40_000, at(0)), carMiles(40_500, at(9 * day))), later.scanHistory()!!.odometer)
    }

    @Test
    fun aCarReadingNoNewerThanTheLastScanAddsNothing() {
        val scans = listOf(scan(0, carScan(corollaVin, odometer = kilometres(64_373.76))), scan(day, carScan(corollaVin)))
        val same = car().copy(scans = scans, odometers = OdometerReadings.of(carMiles(40_000, at(0))))
        assertNull(same.scanHistory()!!.odometer)
    }

    @Test
    fun oneReadingIsNoSpan() {
        assertNull(history(scan(0, carScan(corollaVin, odometer = kilometres(64_373.76))), scan(day, carScan(corollaVin))).odometer)
    }

    @Test
    fun aReadingFromAScanWithoutThisCarsVinIsLeftOut() {
        val history = history(
            scan(0, carScan(corollaVin, odometer = kilometres(64_373.76))),
            scan(day, carScan(civicVin, odometer = kilometres(70_000.0))),
        )
        assertNull(history.odometer)
    }

    private fun carMiles(miles: Int, at: Instant) = OdometerReading(Miles(miles), at, OdometerSource.Car)
}
