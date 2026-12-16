package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ZoneChangeTest {
    private val california = TimeZone.of("America/Los_Angeles")
    private val readings = mapOf("read_freeze_frame" to "frame", "read_monitor_tests" to "tests", "summarize_live_data" to "live")
    private val scannedLastNightInCalifornia = civicWithTwoCodes.copy(
        at = Instant.parse("2026-12-11T05:00:00Z"),
        asOf = Instant.parse("2026-12-11T17:00:00Z"),
    )
    private var phoneZone: TimeZone = TimeZone.UTC

    private fun TestScope.answerer(model: FakeLanguageModel, consultant: Consultant = unusedConsultant) = ModelAndTools(
        model,
        FakeCarTools(readings, snapshot = scannedLastNightInCalifornia, adapter = obdLinkConnected),
        KnownIssues(FakeVehicleKnowledge()),
        FakeMemory(),
        TurnTimer(testScheduler.timeSource, RecordedMarks()),
        consultant,
        {},
        SaveConfirmations(Random(1)),
        unusedFeedback,
        { phoneZone },
    )

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun theNextRequestUsesTheZoneThePhoneMovedToDuringTheCall() = runTest {
        val model = model(listOf(ModelEvent.Text("You have two codes.")))
        val answerer = answerer(model)
        answerer.answer(ModelMessage.UserSaid("What codes do I have?")).words()
        phoneZone = california
        answerer.answer(ModelMessage.UserSaid("When was that scan?")).words()
        assertEquals(
            listOf(TimeZone.UTC, california).map { "- Last scan: ${DayAge.dated(scannedLastNightInCalifornia.at, scannedLastNightInCalifornia.asOf, it)}." },
            model.asked.map { request -> request.facts.lines().single { it.startsWith("- Last scan:") } },
        )
    }

    @Test
    fun aConsultDatesTheScanInTheZoneThePhoneMovedToDuringTheCall() = runTest {
        val consultant = FakeConsultant()
        val answerer = answerer(model(listOf(ModelEvent.ToolCall("consult", mapOf("question" to "Is it bad?"))), listOf(ModelEvent.Text("It is the injector."))), consultant)
        phoneZone = california
        answerer.answer(ModelMessage.UserSaid("Can you take a deeper look?")).words()
        val codes = consultant.asked.single().facts.lines().single { it.startsWith("Trouble codes") }
        assertEquals("Trouble codes from the scan on 2026-12-10, yesterday: P0301 (Cylinder 1 misfire detected); P0171 (System too lean, bank 1).", codes)
    }
}
