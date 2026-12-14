package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ScanDayTest {
    private val california = TimeZone.of("America/Los_Angeles")
    private val tokyo = TimeZone.of("Asia/Tokyo")
    private val nineAtNightInCalifornia = Instant.parse("2026-12-11T05:00:00Z")
    private val nineNextMorningInCalifornia = Instant.parse("2026-12-11T17:00:00Z")
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())
    private val readings = listOf("read_freeze_frame", "read_monitor_tests", "summarize_live_data").associateWith { "Not read in this test." }

    private fun scanned(at: Instant, asOf: Instant) = gtiWithACatalystCode.copy(at = at, asOf = asOf)

    private fun lastScan(car: CarSnapshot, zone: TimeZone) =
        OttoBrief.facts(car, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, zone).lines().single { it.startsWith("- Last scan:") }

    private suspend fun consultCodes(car: CarSnapshot, zone: TimeZone): String {
        val consultant = FakeConsultant()
        val tool = ConsultTool(consultant, FakeCarTools(readings, snapshot = car), KnownIssues(FakeVehicleKnowledge()), {}, { zone })
        tool.run(ModelEvent.ToolCall("consult", mapOf("question" to "Why?")), ConsultWhy.OfferAfterCodes)
        return consultant.asked.single().facts.lines().single { it.startsWith("Trouble codes") }
    }

    @Test
    fun theBriefDatesTheLastScanOnThePhonesDayWithItsAge() {
        val car = scanned(nineAtNightInCalifornia, nineNextMorningInCalifornia)
        assertEquals("- Last scan: 2026-12-10, yesterday.", lastScan(car, california))
        assertEquals("- Last scan: 2026-12-11, today.", lastScan(car, TimeZone.UTC))
        assertEquals("- Last scan: 2026-12-11, yesterday.", lastScan(car, tokyo))
    }

    @Test
    fun theBriefCountsDaysSinceAnOlderScan() {
        val car = scanned(nineAtNightInCalifornia, Instant.parse("2026-12-13T05:00:00Z"))
        assertEquals("- Last scan: 2026-12-10, 2 days ago.", lastScan(car, california))
        assertEquals("- Last scan: 2026-12-11, 2 days ago.", lastScan(car, tokyo))
    }

    @Test
    fun aConsultDatesTheScanOnThePhonesDayWithItsAge() = runTest {
        val car = scanned(nineAtNightInCalifornia, nineNextMorningInCalifornia)
        val codes = "P0420 (Catalyst efficiency below threshold, bank 1)."
        assertEquals("Trouble codes from the scan on 2026-12-10, yesterday: $codes", consultCodes(car, california))
        assertEquals("Trouble codes from the scan on 2026-12-11, today: $codes", consultCodes(car, TimeZone.UTC))
        assertEquals("Trouble codes from the scan on 2026-12-11, yesterday: $codes", consultCodes(car, tokyo))
    }
}
