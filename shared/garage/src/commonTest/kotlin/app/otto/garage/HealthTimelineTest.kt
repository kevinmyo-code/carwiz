package app.otto.garage

import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class HealthTimelineTest {
    private val stored = carScan(stored = codes("P0171"))
    private val pending = carScan(pending = codes("P0171"))
    private val permanent = carScan(permanent = codes("P0171"))

    @Test
    fun aCarWithNoScanHasNoTimeline() {
        assertNull(healthCar().healthTimeline(healthNow, TimeZone.UTC))
    }

    @Test
    fun aCodeThatCameBackHasOneSpanForEachTimeItWasOn() {
        val timeline = healthCar(
            scanOn("2026-07-14", stored),
            scanOn("2026-07-20", stored),
            scanOn("2026-07-25"),
            scanOn("2026-08-16", stored),
            scanOn("2026-09-05"),
        ).timeline()
        assertEquals(listOf("Stored 2026-07-14 to 2026-07-20", "Stored 2026-08-16 to 2026-08-16"), timeline.spans("P0171"))
        assertEquals(LaneEnd.LastSeen(noon("2026-08-16")), timeline.lane("P0171").end)
    }

    @Test
    fun aScanThatDidNotReadTheKindNeitherEndsNorExtendsASpan() {
        val unread = carScan(stored = Reading.NotRead.TimedOut)
        val seenLast = healthCar(scanOn("2026-11-01", stored), scanOn("2026-11-10", unread)).timeline()
        assertEquals(listOf("Stored 2026-11-01 to 2026-11-01"), seenLast.spans("P0171"))
        assertEquals(LaneEnd.LastSeen(noon("2026-11-01")), seenLast.lane("P0171").end)
        val seenAgain = healthCar(scanOn("2026-11-01", stored), scanOn("2026-11-10", unread), scanOn("2026-11-20", stored)).timeline()
        assertEquals(listOf("Stored 2026-11-01 to 2026-11-20"), seenAgain.spans("P0171"))
    }

    @Test
    fun aPendingCodeThatTurnsStoredIsPendingUntilAScanFindsItStored() {
        val timeline = healthCar(scanOn("2026-11-01", pending), scanOn("2026-11-10", stored), scanOn("2026-11-20", stored)).timeline()
        assertEquals(listOf("Pending 2026-11-01 to 2026-11-10", "Stored 2026-11-10 to 2026-11-20"), timeline.spans("P0171"))
    }

    @Test
    fun aStoredCodeThatDropsToPendingIsStoredOnlyUntilItsLastStoredSighting() {
        val timeline = healthCar(scanOn("2026-11-01", stored), scanOn("2026-11-10", stored), scanOn("2026-11-20", pending)).timeline()
        assertEquals(listOf("Stored 2026-11-01 to 2026-11-10", "Pending 2026-11-10 to 2026-11-20"), timeline.spans("P0171"))
    }

    @Test
    fun aClearWithNoScanAfterItEndsTheSpanAtTheClear() {
        val timeline = healthCar(scanOn("2026-11-01", stored), clears = listOf(clearOn("2026-11-21", "P0171"))).timeline()
        assertEquals(listOf("Stored 2026-11-01 to 2026-11-21"), timeline.spans("P0171"))
        assertEquals(LaneEnd.LastSeen(noon("2026-11-21")), timeline.lane("P0171").end)
        assertEquals(HealthNote.Cleared(noon("2026-11-21"), confirmed = true), timeline.note)
    }

    @Test
    fun aCodeSeenAgainAfterAClearStartsANewSpan() {
        val timeline = healthCar(scanOn("2026-11-01", stored), scanOn("2026-11-30", stored), clears = listOf(clearOn("2026-11-21", "P0171"))).timeline()
        assertEquals(listOf("Stored 2026-11-01 to 2026-11-21", "Stored 2026-11-30 to 2026-11-30"), timeline.spans("P0171"))
    }

    @Test
    fun aClearThatDidNotEndClearedMovesNoSpan() {
        val ends = listOf(ClearEnd.Unconfirmed, ClearEnd.CameBack(listOf(dtc("P0171"))))
        for (end in ends) {
            val timeline = healthCar(scanOn("2026-11-01", stored), clears = listOf(clearOn("2026-11-21", "P0171", end = end))).timeline()
            assertEquals(listOf("Stored 2026-11-01 to 2026-11-01"), timeline.spans("P0171"))
        }
    }

    @Test
    fun aCodeLeftOnlyPermanentAfterAClearWasNeverGone() {
        val both = carScan(stored = codes("P0171"), permanent = codes("P0171"))
        val timeline = healthCar(scanOn("2026-11-01", both), scanOn("2026-11-22", permanent), clears = listOf(clearOn("2026-11-21", "P0171"))).timeline()
        assertEquals(listOf("Stored 2026-11-01 to 2026-11-22"), timeline.spans("P0171"))
        assertEquals(LaneEnd.OnNow, timeline.lane("P0171").end)
    }

    @Test
    fun aSingleSightingIsOnePoint() {
        val span = healthCar(scanOn("2026-11-01", stored), scanOn("2026-11-10")).timeline().lane("P0171").spans.single().span
        assertEquals(span.from, span.until)
    }

    @Test
    fun aCodeInTheLatestScanStopsAtThatScanAndNotAtNow() {
        val timeline = healthCar(scanOn("2026-11-01", stored), scanOn("2026-12-10", stored)).timeline()
        assertEquals(LaneEnd.OnNow, timeline.lane("P0171").end)
        assertEquals(timeline.scans.last(), timeline.lane("P0171").spans.single().span.until)
        assertTrue(timeline.scans.last() < 1)
    }

    @Test
    fun lanesAreNewestLastSeenFirst() {
        val timeline = healthCar(scanOn("2026-10-01", carScan(stored = codes("P0456", "P0171"))), scanOn("2026-11-01", stored), scanOn("2026-11-02")).timeline()
        assertEquals(listOf(dtc("P0171"), dtc("P0456")), timeline.codes.map { it.code })
    }

    @Test
    fun aCarWithTwoWeeksOfHistoryIsDrawnFromItsFirstScanWithDates() {
        val timeline = healthCar(scanOn("2026-12-08"), scanOn("2026-12-22")).timeline()
        assertEquals(noon("2026-12-08"), timeline.window.since)
        assertEquals(listOf(0.0, 1.0), timeline.scans)
        assertEquals(HealthTicks.Days(listOf(tick(0.0, 8), tick(0.5, 15), tick(1.0, 22))), timeline.ticks)
    }

    @Test
    fun aNewCarStillGetsAWindowTwoWeeksWide() {
        val timeline = healthCar(scanOn("2026-12-21")).timeline()
        assertEquals(healthNow - 14.days, timeline.window.from)
        assertEquals(noon("2026-12-21"), timeline.window.since)
    }

    @Test
    fun aLongHistoryIsDrawnForItsLastSixMonthsAndKeepsTheOlderCodes() {
        val timeline = healthCar(
            scanOn("2026-02-01", carScan(stored = codes("P0300"))),
            scanOn("2026-03-01", carScan(stored = codes("P0420"))),
            scanOn("2026-06-01", stored),
            scanOn("2026-07-10", stored),
            scanOn("2026-07-20"),
        ).timeline()
        assertEquals(noon("2026-06-22"), timeline.window.from)
        assertNull(timeline.window.since)
        assertEquals(2, timeline.scans.size)
        assertEquals((7..12).toList(), (timeline.ticks as HealthTicks.Months).ticks.map { it.date.month.ordinal + 1 })
        assertEquals(0.0, timeline.lane("P0171").spans.single().span.from)
        assertEquals(listOf(EarlierCode(dtc("P0420"), noon("2026-03-01")), EarlierCode(dtc("P0300"), noon("2026-02-01"))), timeline.earlier)
    }

    @Test
    fun aCodeClearedBeforeTheFirstKeptScanIsNotLost() {
        val timeline = healthCar(scanOn("2026-11-01"), clears = listOf(clearOn("2026-10-01", "P0171"))).timeline()
        assertEquals(listOf(EarlierCode(dtc("P0171"), noon("2026-10-01"))), timeline.earlier)
        assertTrue(timeline.codes.isEmpty())
    }

    @Test
    fun theEngineLightHasASpanForEachTimeItWasOn() {
        val lit = carScan(readiness = readiness(engineLight = true))
        val unread = carScan(readiness = Reading.NotRead.TimedOut)
        val timeline = healthCar(scanOn("2026-07-14", lit), scanOn("2026-07-16", unread), scanOn("2026-07-20", lit), scanOn("2026-07-25"), scanOn("2026-08-16", lit)).timeline()
        assertEquals(listOf("2026-07-14 to 2026-07-20", "2026-08-16 to 2026-08-16"), timeline.engineLight.map { it.days() })
        assertTrue(healthCar(scanOn("2026-07-14")).timeline().engineLight.isEmpty())
    }

    @Test
    fun theCarPageShowsTheBlockForACodeOrForTwoScans() {
        assertFalse(healthCar(scanOn("2026-12-20")).timeline().fillsABlock)
        assertTrue(healthCar(scanOn("2026-12-20"), scanOn("2026-12-21")).timeline().fillsABlock)
        assertTrue(healthCar(scanOn("2026-12-20", stored)).timeline().fillsABlock)
    }

    private fun tick(at: Double, day: Int) = HealthTick(at, LocalDate(2026, 12, day))

    @Test
    fun theEngineLightIsOnNowOnlyWhenTheLastScanThatReadItSaysSo() {
        val lit = carScan(readiness = readiness(engineLight = true))
        val unread = carScan(readiness = Reading.NotRead.TimedOut)
        assertTrue(healthCar(scanOn("2026-07-14", lit), scanOn("2026-07-16", unread)).timeline().engineLightOnNow)
        assertTrue(!healthCar(scanOn("2026-07-14", lit), scanOn("2026-07-16")).timeline().engineLightOnNow)
    }
}
