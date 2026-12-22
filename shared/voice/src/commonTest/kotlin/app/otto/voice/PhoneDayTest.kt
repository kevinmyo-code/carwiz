package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class PhoneDayTest {
    private val california = TimeZone.of("America/Los_Angeles")
    private val tokyo = TimeZone.of("Asia/Tokyo")
    private val nineAtNightInCalifornia = Instant.parse("2026-12-11T05:00:00Z")
    private val oneInTheMorningInTokyo = Instant.parse("2026-12-10T16:00:00Z")
    private val nothingRemembered = Recall.Known.Nothing
    private val readings = listOf("read_freeze_frame", "read_monitor_tests", "summarize_live_data").associateWith { "Not read in this test." }

    private fun carSeenAt(at: Instant, asOf: Instant = at + 1.hours, log: List<ServiceEntry> = emptyList()) = gtiWithACatalystCode.copy(
        setup = gtiWithACatalystCode.setup.copy(
            odometer = OdometerFacts(OdometerReadings.of(OdometerReading(Miles(41_200), at, OdometerSource.Car)), asOf),
            log = log,
        ),
    )

    private fun facts(car: CarSnapshot, zone: TimeZone) =
        OttoBrief.facts(car, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, zone).lines()

    private fun odometerLine(at: Instant, zone: TimeZone, asOf: Instant = at + 1.hours) =
        facts(carSeenAt(at, asOf), zone).single { it.startsWith("- Odometer:") }

    private fun logLine(at: Instant, zone: TimeZone) =
        facts(carSeenAt(at, log = listOf(ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(2, at), null, EntrySource.Call))), zone)
            .single { it.startsWith("- Maintenance log") }

    private suspend fun TestScope.knownIssues(pack: KnowledgePack, zone: TimeZone): String {
        val issues = KnownIssues(FakeVehicleKnowledge(KnowledgeLookup.Found(pack)))
        backgroundScope.launch { issues.keepLooking() }
        val lookUp = ModelEvent.ToolCall("look_up_known_issues", emptyMap())
        return OttoTool.answer(lookUp, toolPorts(car = m3Car, issues = issues), Units.UsCustomary, pack.readAt, zone).told
    }

    private suspend fun TestScope.readOn(at: Instant, zone: TimeZone): String = knownIssues(m3Pack.copy(readAt = at), zone).lines().first()

    @Test
    fun anOdometerReadingIsDatedOnThePhonesDayInCalifornia() {
        assertEquals("- Odometer: 41200 miles read from the car on 2026-12-10, today.", odometerLine(nineAtNightInCalifornia, california))
        assertEquals("- Odometer: 41200 miles read from the car on 2026-12-11, today.", odometerLine(nineAtNightInCalifornia, TimeZone.UTC))
    }

    @Test
    fun anOdometerReadingIsDatedOnThePhonesDayAheadOfUtc() {
        assertEquals("- Odometer: 41200 miles read from the car on 2026-12-11, today.", odometerLine(oneInTheMorningInTokyo, tokyo))
        assertEquals("- Odometer: 41200 miles read from the car on 2026-12-10, today.", odometerLine(oneInTheMorningInTokyo, TimeZone.UTC))
    }

    @Test
    fun aReadingLastNightIsYesterdayOnThePhoneEvenWithinADay() {
        val nineNextMorningInCalifornia = Instant.parse("2026-12-11T17:00:00Z")
        assertEquals(
            "- Odometer: 41200 miles read from the car on 2026-12-10, yesterday.",
            odometerLine(nineAtNightInCalifornia, california, asOf = nineNextMorningInCalifornia),
        )
        assertEquals(
            "- Odometer: 41200 miles read from the car on 2026-12-11, today.",
            odometerLine(nineAtNightInCalifornia, TimeZone.UTC, asOf = nineNextMorningInCalifornia),
        )
    }

    @Test
    fun aServiceToldInMonthsIsCountedBackFromThePhonesDay() {
        assertEquals("- Maintenance log, newest first, each with its entry number: #1 tire rotation about 2 months before 2026-12-10.", logLine(nineAtNightInCalifornia, california))
        assertEquals("- Maintenance log, newest first, each with its entry number: #1 tire rotation about 2 months before 2026-12-11.", logLine(nineAtNightInCalifornia, TimeZone.UTC))
        assertEquals("- Maintenance log, newest first, each with its entry number: #1 tire rotation about 2 months before 2026-12-11.", logLine(oneInTheMorningInTokyo, tokyo))
    }

    @Test
    fun knownIssuesSayTheDayTheyWereReadOnThePhone() = runTest {
        val records = "Records for the 2011 BMW M3 from NHTSA, the US safety agency"
        assertEquals("$records, read on 2026-12-10.", readOn(nineAtNightInCalifornia, california))
        assertEquals("$records, read on 2026-12-11.", readOn(nineAtNightInCalifornia, TimeZone.UTC))
        assertEquals("$records, read on 2026-12-11.", readOn(oneInTheMorningInTokyo, tokyo))
    }

    @Test
    fun aConsultDatesTheOdometerOnThePhonesDay() = runTest {
        val consultant = FakeConsultant()
        val tool = ConsultTool(
            consultant,
            FakeCarTools(readings, snapshot = carSeenAt(nineAtNightInCalifornia)),
            KnownIssues(FakeVehicleKnowledge()),
            {},
            { california },
        )
        tool.run(ModelEvent.ToolCall("consult", mapOf("question" to "Why?")), ConsultWhy.OfferAfterCodes)
        val facts = consultant.asked.single().facts
        assertTrue("- Odometer: 41200 miles read from the car on 2026-12-10." in facts, facts)
    }

    @Test
    fun aToolReplyDatesTheLastReadingOnThePhonesDay() = runTest {
        val last = OdometerReading(Miles(64_000), nineAtNightInCalifornia, OdometerSource.Told)
        val told = OttoTool.answer(
            ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "6400")),
            toolPorts(book = RecordingBook(last = last)),
            Units.UsCustomary,
            nineAtNightInCalifornia + 1.hours,
            california,
        ).told
        assertTrue("the last reading, 64000 miles told by the user on 2026-12-10." in told, told)
    }

    @Test
    fun aDayTheUserOrNhtsaGaveStaysThatDayInEveryZone() = runTest {
        val oilOnTheFirst = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), null, EntrySource.Call)
        val car = carSeenAt(nineAtNightInCalifornia, log = listOf(oilOnTheFirst))
        listOf(california, tokyo).forEach { zone ->
            assertEquals("- Maintenance log, newest first, each with its entry number: #1 oil change on 2026-09-01.", facts(car, zone).single { it.startsWith("- Maintenance log") })
        }
        val report = knownIssues(m3Pack, california)
        assertTrue("reported 2020-01-15" in report && "newest filed 2023-09-05" in report, report)
    }

    @Test
    fun theNewestModelYearFollowsThePhonesYear() = runTest {
        val newYearsEveInCalifornia = Instant.parse("2027-01-01T04:00:00Z")
        suspend fun save(zone: TimeZone) = OttoTool.answer(
            ModelEvent.ToolCall("save_car_details", mapOf("year" to "2028")),
            toolPorts(book = RecordingBook()),
            Units.UsCustomary,
            newYearsEveInCalifornia,
            zone,
        ).told
        assertEquals("Nothing was saved. Not understood, so not saved: year \"2028\" (send a model year from 1981 to 2027).", save(california))
        assertEquals("Saved year 2028.", save(TimeZone.UTC))
    }

    @Test
    fun aServiceDoneTodayInTokyoIsNotInTheFuture() = runTest {
        suspend fun log(zone: TimeZone) = OttoTool.answer(
            ModelEvent.ToolCall("log_service", mapOf("item" to "oil_change", "done_on" to "2026-12-11")),
            toolPorts(maintenance = RecordingMaintenance()),
            Units.UsCustomary,
            oneInTheMorningInTokyo,
            zone,
        )
        val saved = log(tokyo)
        assertIs<ToolAnswer.Saved>(saved, saved.told)
        assertEquals(CleanSave.ServiceLogged(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-12-11")), null, LocalDate.parse("2026-12-11")), saved.save)
        assertTrue("send a past date" in log(TimeZone.UTC).told)
    }

    @Test
    fun aServiceOnTheUtcDayIsStillInTheFutureLateEveningInCalifornia() = runTest {
        suspend fun log(day: String) = OttoTool.answer(
            ModelEvent.ToolCall("log_service", mapOf("item" to "oil_change", "done_on" to day)),
            toolPorts(maintenance = RecordingMaintenance()),
            Units.UsCustomary,
            nineAtNightInCalifornia,
            california,
        )
        assertTrue("send a past date" in log("2026-12-11").told)
        val saved = log("2026-12-10")
        assertIs<ToolAnswer.Saved>(saved, saved.told)
        assertEquals(CleanSave.ServiceLogged(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 12, 10)), null, LocalDate(2026, 12, 10)), saved.save)
    }
}
