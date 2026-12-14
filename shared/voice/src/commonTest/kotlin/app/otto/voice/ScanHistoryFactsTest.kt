package app.otto.voice

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.OdometerSpan
import app.otto.model.ScanHistory
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class ScanHistoryFactsTest {
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())
    private val first = Instant.parse("2026-11-01T08:00:00Z")
    private val last = Instant.parse("2026-12-11T08:00:00Z")
    private val catalyst = CarCode("P0420", "Catalyst efficiency below threshold, bank 1")
    private val evap = CarCode("P0442", "Evaporative emission system leak detected, small leak")
    private val misfire = CarCode("P0300", "Random or multiple cylinder misfire detected")

    private fun history(codes: List<CodeHistory<CarCode>>, odometer: OdometerSpan? = null, scans: Int = 4) =
        ScanHistory(scans, first, last, codes, odometer)

    private fun factLines(history: ScanHistory<CarCode>, units: Units = Units.UsCustomary, zone: TimeZone = TimeZone.UTC): List<String> =
        OttoBrief.facts(gtiWithACatalystCode.copy(history = history), obdLinkConnected, issuesNotLookedUp, nothingRemembered, units, zone).lines()

    private fun historyLines(history: ScanHistory<CarCode>, units: Units = Units.UsCustomary, zone: TimeZone = TimeZone.UTC): List<String> =
        factLines(history, units, zone).dropWhile { !it.startsWith("- Scan history:") }.takeWhile { !it.startsWith("- OBD adapter:") }

    private fun reading(miles: Int, at: Instant) = OdometerReading(Miles(miles), at, OdometerSource.Car)

    private val whenCatalystSet = listOf(
        FrameValue("engine speed", "rpm", 0, Measured.Value(2_100.0)),
        FrameValue("vehicle speed", "mph", 0, Measured.Value(44.7)),
        FrameValue("coolant temperature", "°F", 0, Measured.Value(190.4)),
    )

    @Test
    fun ottoHearsWhatTheCarRecordedWhenACodeSetOnThatCodesLine() {
        val code = CodeHistory(catalyst.copy(setAt = whenCatalystSet), first, last, cameBack = null, InLatestScan.Present)
        assertEquals(
            "- P0420: first seen 2026-11-01, in the latest scan. " +
                "Freeze frame when it set: engine speed 2100 rpm, vehicle speed 45 mph, coolant temperature 190 °F.",
            historyLines(history(listOf(code)))[1],
        )
    }

    @Test
    fun ottoHearsWhenEachCodeFirstShowedWhetherItIsInTheLatestScanAndWhetherItCameBack() {
        val codes = listOf(
            CodeHistory(catalyst, first, last, cameBack = null, InLatestScan.Present),
            CodeHistory(misfire, first + 5.days, last, cameBack = last, InLatestScan.Present),
            CodeHistory(evap, first, first + 10.days, cameBack = null, InLatestScan.NotPresent(since = first + 20.days, monitorsReset = false)),
        )
        assertEquals(
            listOf(
                "- Scan history: 4 scans, 2026-11-01 to 2026-12-11. A code that went away can come back, so never call one fixed.",
                "- P0420: first seen 2026-11-01, in the latest scan.",
                "- P0300: first seen 2026-11-06, came back 2026-12-11, in the latest scan.",
                "- P0442 (Evaporative emission system leak detected, small leak): first seen 2026-11-01, not present since 2026-11-21.",
            ),
            historyLines(history(codes)),
        )
    }

    @Test
    fun aCodeInTheLatestScanIsNotNamedAgainButAGoneOneIs() {
        val codes = listOf(
            CodeHistory(catalyst, first, last, cameBack = null, InLatestScan.Present),
            CodeHistory(evap, first, first + 10.days, cameBack = null, InLatestScan.NotPresent(since = first + 20.days, monitorsReset = false)),
        )
        val lines = historyLines(history(codes))
        assertFalse(lines.any { catalyst.meaning in it }, "$lines")
        assertTrue(lines.any { evap.meaning in it }, "$lines")
    }

    @Test
    fun aCodeNoLongerSeenIsNeverCalledFixed() {
        val gone = CodeHistory(evap, first, first + 10.days, cameBack = null, InLatestScan.NotPresent(since = first + 20.days, monitorsReset = false))
        val lines = historyLines(history(listOf(gone)))
        assertTrue(lines.any { "not present since" in it }, "$lines")
        assertFalse(lines.any { "fixed" in it && "never call one fixed" !in it }, "$lines")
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
        val facts = factLines(ScanHistory.ofOneScan(last, listOf(catalyst)))
        assertTrue(facts.none { it.startsWith("- Scan history:") || it.startsWith("- Odometer across scans:") }, "$facts")
    }

    @Test
    fun theCodeListStopsAtTheCapAndCountsTheOlderCodesLeftOut() {
        val codes = (0 until ScanHistoryFacts.MOST_CODES + 2).map { index ->
            CodeHistory(CarCode("P03" + index.toString().padStart(2, '0'), "Cylinder misfire"), first, last - index.days, null, InLatestScan.Present)
        }
        val lines = historyLines(history(codes))
        assertEquals(codes.take(ScanHistoryFacts.MOST_CODES).map { it.code.code }, lines.filter { it.startsWith("- P03") }.map { it.substring(2, 7) })
        assertTrue(lines.first().startsWith("- Scan history: 4 scans, 2026-11-01 to 2026-12-11, 2 more codes."), "$lines")
    }

    @Test
    fun oneCodeLeftOutIsCountedInTheSingular() {
        val codes = (0..ScanHistoryFacts.MOST_CODES).map { CodeHistory(CarCode("P03" + it.toString().padStart(2, '0'), "Misfire"), first, last - it.days, null, InLatestScan.Present) }
        assertTrue(", 1 more code." in historyLines(history(codes)).first())
    }

    @Test
    fun theWorstCaseBlockStaysWithinItsBudget() {
        val longMeaning = "Electric/Auxiliary Transmission Fluid Pump Control Module Internal Temperature Sensor Circuit Range/Performance"
        val worstFrame = listOf(
            FrameValue("engine speed", "rpm", 0, Measured.Value(16_383.75)),
            FrameValue("vehicle speed", "km/h", 0, Measured.Value(255.0)),
            FrameValue("coolant temperature", "°C", 0, Measured.Value(-40.0)),
        )
        val codes = (0 until 40).map { index ->
            val gone = InLatestScan.NotPresent(since = last - index.days, monitorsReset = true)
            CodeHistory(CarCode("P0C" + index.toString().padStart(2, '0'), longMeaning, worstFrame), first, last - index.days, cameBack = last - index.days, gone)
        }
        val span = OdometerSpan(reading(199_000, first), reading(299_000, last))
        val lines = historyLines(history(codes, span, scans = 9_999), Units.Metric)
        assertTrue(lines.size <= 5, "$lines")
        assertTrue(lines.sumOf { it.length } <= ScanHistoryFacts.MOST_CHARS, "${lines.sumOf { it.length }}: $lines")
        assertTrue(lines.any { it.startsWith("- P0C00 ($longMeaning)") && it.endsWith("coolant temperature -40 °C.") }, "$lines")
    }

    @Test
    fun theOdometerSpanGivesTheDistancePerDayInTheUsersUnits() {
        val span = OdometerSpan(reading(40_000, first), reading(41_200, last))
        assertEquals(
            "- Odometer across scans: 40000 miles on 2026-11-01 to 41200 miles on 2026-12-11, about 30.0 miles a day.",
            historyLines(history(emptyList(), span)).last(),
        )
        assertTrue(historyLines(history(emptyList(), span), Units.Metric).last().endsWith("about 48.3 kilometres a day."))
    }

    @Test
    fun readingsOnTheSameDayOrGoingDownGiveNoRate() {
        val sameDay = OdometerSpan(reading(40_000, last - 2.days / 24), reading(40_030, last))
        val down = OdometerSpan(reading(41_200, first), reading(40_000, last))
        assertTrue(historyLines(history(emptyList(), sameDay)).last().endsWith("2026-12-11."))
        assertTrue(historyLines(history(emptyList(), down)).last().endsWith("2026-12-11."))
    }

    @Test
    fun everyDayIsTheDayOnThePhoneNotInUtc() {
        val afterUtcMidnight = Instant.parse("2026-11-01T03:00:00Z")
        val gone = InLatestScan.NotPresent(since = afterUtcMidnight, monitorsReset = false)
        val code = CodeHistory(evap, afterUtcMidnight, afterUtcMidnight, cameBack = afterUtcMidnight, gone)
        val span = OdometerSpan(reading(40_000, afterUtcMidnight), reading(40_030, afterUtcMidnight))
        val lines = historyLines(ScanHistory(2, afterUtcMidnight, afterUtcMidnight, listOf(code), span), zone = TimeZone.of("America/Los_Angeles"))
        assertEquals(
            listOf(
                "- Scan history: 2 scans, 2026-10-31 to 2026-10-31. A code that went away can come back, so never call one fixed.",
                "- P0442 (${evap.meaning}): first seen 2026-10-31, came back 2026-10-31, not present since 2026-10-31.",
                "- Odometer across scans: 40000 miles on 2026-10-31 to 40030 miles on 2026-10-31.",
            ),
            lines,
        )
    }

    @Test
    fun noOdometerSpanAddsNoOdometerLine() {
        assertTrue(historyLines(history(emptyList())).none { it.startsWith("- Odometer across scans:") })
    }
}
