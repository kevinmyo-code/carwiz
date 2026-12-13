package app.otto.voice

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.OdometerTrend
import app.otto.model.ScanHistory
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class ScanHistoryFactsTest {
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())
    private val first = Instant.parse("2026-11-01T08:00:00Z")
    private val last = Instant.parse("2026-12-11T08:00:00Z")
    private val catalyst = CarCode("P0420", "Catalyst efficiency below threshold, bank 1")
    private val evap = CarCode("P0442", "Evaporative emission system leak detected, small leak")
    private val misfire = CarCode("P0300", "Random or multiple cylinder misfire detected")

    private fun history(codes: List<CodeHistory<CarCode>>, odometer: OdometerTrend = OdometerTrend.NotRead, scans: Int = 4) =
        ScanHistory(scans, first, last, codes, odometer)

    private fun factLines(history: ScanHistory<CarCode>, units: Units = Units.UsCustomary): List<String> =
        OttoBrief.facts(gtiWithACatalystCode.copy(history = history), obdLinkConnected, nothingRemembered, units).lines()

    private fun historyLines(history: ScanHistory<CarCode>, units: Units = Units.UsCustomary): List<String> =
        factLines(history, units).dropWhile { !it.startsWith("- Scan history:") }.takeWhile { !it.startsWith("- OBD adapter:") }

    private fun reading(miles: Int, at: Instant) = OdometerReading(Miles(miles), at, OdometerSource.Car)

    @Test
    fun ottoHearsWhenEachCodeFirstShowedWhetherItIsInTheLatestScanAndWhetherItCameBack() {
        val codes = listOf(
            CodeHistory(catalyst, first, last, cameBack = null, InLatestScan.Present),
            CodeHistory(misfire, first + 5.days, last, cameBack = last, InLatestScan.Present),
            CodeHistory(evap, first, first + 10.days, cameBack = null, InLatestScan.NotPresent(since = first + 20.days, monitorsReset = false)),
        )
        assertEquals(
            listOf(
                "- Scan history: 4 scans from 2026-11-01 to 2026-12-11. A code no longer present may come back, so never say it is fixed.",
                "- P0420 (Catalyst efficiency below threshold, bank 1): first seen 2026-11-01, present in the latest scan.",
                "- P0300 (Random or multiple cylinder misfire detected): first seen 2026-11-06, came back 2026-12-11 after a scan " +
                    "without it, present in the latest scan.",
                "- P0442 (Evaporative emission system leak detected, small leak): first seen 2026-11-01, last seen 2026-11-11, " +
                    "not present in the latest scan or any scan since 2026-11-21.",
                "- Odometer across scans: not read in any of the 4 scans.",
            ),
            historyLines(history(codes)),
        )
    }

    @Test
    fun aCodeNoLongerSeenIsNeverCalledFixed() {
        val gone = CodeHistory(evap, first, first + 10.days, cameBack = null, InLatestScan.NotPresent(since = first + 20.days, monitorsReset = false))
        val lines = historyLines(history(listOf(gone)))
        assertTrue(lines.any { "not present in the latest scan" in it }, "$lines")
        assertFalse(lines.any { "fixed" in it && "never say it is fixed" !in it }, "$lines")
    }

    @Test
    fun aCodeMayHaveBeenClearedOnlyWhenTheMonitorsResetAsItWent() {
        val line = { reset: Boolean ->
            val gone = CodeHistory(evap, first, first + 10.days, cameBack = null, InLatestScan.NotPresent(since = first + 20.days, monitorsReset = reset))
            historyLines(history(listOf(gone))).single { it.startsWith("- P0442") }
        }
        assertTrue("may have been cleared" in line(true), line(true))
        assertFalse("cleared" in line(false), line(false))
    }

    @Test
    fun aCodeTheLatestScanDidNotCheckIsNeverCalledPresent() {
        val unchecked = CodeHistory(evap, first, first + 10.days, cameBack = null, InLatestScan.NotChecked)
        val line = historyLines(history(listOf(unchecked))).single { it.startsWith("- P0442") }
        assertTrue("not checked in the latest scan" in line, line)
        assertFalse("present" in line, line)
    }

    @Test
    fun aSingleScanAddsNoHistoryBeyondTheLatestScan() {
        val facts = factLines(oneScan(last, listOf(catalyst)))
        assertTrue(facts.none { it.startsWith("- Scan history:") || it.startsWith("- Odometer across scans:") }, "$facts")
    }

    @Test
    fun theCodeListStopsAtTheCapAndCountsTheOlderCodesLeftOut() {
        val codes = (0 until ScanHistoryFacts.MOST_CODES + 2).map { index ->
            CodeHistory(CarCode("P03" + index.toString().padStart(2, '0'), "Cylinder misfire"), first, last - index.days, null, InLatestScan.Present)
        }
        val lines = historyLines(history(codes))
        assertEquals(codes.take(ScanHistoryFacts.MOST_CODES).map { it.code.code }, lines.filter { it.startsWith("- P03") }.map { it.substring(2, 7) })
        assertTrue("- 2 older codes from the scan history are not listed." in lines, "$lines")
    }

    @Test
    fun oneCodeLeftOutIsCountedInTheSingular() {
        val codes = (0..ScanHistoryFacts.MOST_CODES).map { CodeHistory(CarCode("P03" + it.toString().padStart(2, '0'), "Misfire"), first, last - it.days, null, InLatestScan.Present) }
        assertTrue("- 1 older code from the scan history is not listed." in historyLines(history(codes)))
    }

    @Test
    fun theOdometerTrendGivesTheDistancePerDayInTheUsersUnits() {
        val trend = OdometerTrend.Across(reading(40_000, first), reading(41_200, last), readings = 2)
        assertEquals(
            "- Odometer across scans: read in 2 of 4 scans, from 40000 miles read from the car on 2026-11-01 to 41200 miles " +
                "read from the car on 2026-12-11, about 30.0 miles a day.",
            historyLines(history(emptyList(), trend)).last(),
        )
        assertTrue(historyLines(history(emptyList(), trend), Units.Metric).last().endsWith("about 48.3 kilometres a day."))
    }

    @Test
    fun readingsOnTheSameDayOrGoingDownGiveNoRate() {
        val sameDay = OdometerTrend.Across(reading(40_000, last - 2.days / 24), reading(40_030, last), readings = 2)
        val down = OdometerTrend.Across(reading(41_200, first), reading(40_000, last), readings = 3)
        assertTrue(historyLines(history(emptyList(), sameDay)).last().endsWith("2026-12-11."))
        assertTrue(historyLines(history(emptyList(), down)).last().endsWith("2026-12-11."))
    }

    @Test
    fun oneOdometerReadingIsNoTrendYet() {
        assertEquals(
            "- Odometer across scans: read in 1 of 4 scans, 40000 miles read from the car on 2026-11-01, so there is no trend yet.",
            historyLines(history(emptyList(), OdometerTrend.Once(reading(40_000, first)))).last(),
        )
    }
}
