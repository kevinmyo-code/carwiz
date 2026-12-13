package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.voice.demo.PlaceholderClips
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class FirstPersonTest {
    private val nameAlone = Regex("\\bOtto\\b")
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())
    private val adapters = listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before, AdapterSeen.ConnectedNow("OBDLink CX"), AdapterSeen.ConnectedNow(null))
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val loggedServices = listOf(
        ServiceEntry(ServiceItem.OilChange, DoneWhen.On(Instant.parse("2026-09-01T00:00:00Z")), Miles(61_500), EntrySource.Call),
        ServiceEntry(ServiceItem.TireRotation, DoneWhen.About(0, now), null, EntrySource.App),
        ServiceEntry(ServiceItem.BrakePads, DoneWhen.About(3, now), null, EntrySource.Call),
    )
    private val gtiWithALog = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(log = loggedServices, quickCheck = ServiceItem.entries))
    private val gtiNotSetUpWithAQuickCheck = gtiNotSetUp.copy(setup = gtiNotSetUp.setup.copy(log = loggedServices, quickCheck = ServiceItem.entries))
    private val cars = listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode, gtiWithALog, gtiNotSetUpWithAQuickCheck, civicWithTwoCodes)
    private val codes = gtiWithACatalystCode.codes

    private val setupAnswers: List<String> = (
        SetupStop.entries.map { SetupResult.Stopped(it) } +
            SetupStage.entries.map { SetupResult.StillTrying(it) } +
            listOf(
                SetupResult.Connected("OBDLink CX", codes),
                SetupResult.Connected(null, emptyList()),
                SetupResult.NeedsName("OBDLink CX", codes),
                SetupResult.NeedsName(null, null),
            )
        ).map(SetupReport::of)

    private val portAnswers: List<String> = cars.flatMap { car ->
        listOf(PortLocation.Found("under the dashboard"), PortLocation.NotInTable).map(::FakePortLocations).map { PortReport.of(car, it) }
    } + PortReport.USUAL_SPOT

    private val toolTexts: List<String> = OttoTool.entries.flatMap { tool ->
        listOf(tool.description) + Units.entries.flatMap { units -> tool.parameters(units).map { it.description } }
    }

    private val consultAnswers: List<String> = ConsultRefusal.entries.map { it.told } + ToolOutcome.Offer(ConsultWhy.UserAsked).result +
        listOf(ConsultReply.Answered("It is likely the injector.", reused = false), ConsultReply.DailyCapReached, ConsultReply.StillRunning).map { ConsultReport.of(it).result }

    private val factTexts: List<String> = Units.entries.flatMap { units ->
        cars.flatMap { car -> adapters.map { OttoBrief.facts(car, it, nothingRemembered, units) } }
    }

    private val spokenLines: List<String> =
        listOf(OttoBrief.CHECKING_THE_CAR, OttoBrief.LOOKING_INTO_IT, OttoBrief.DEEPER_LOOK_FAILED, OttoBrief.DEEPER_LOOK_OFFER, OttoBrief.TOOL_GAVE_NO_ANSWER, OttoBrief.PHOTO_SHOWN_EARLIER) +
            cars.map { OpeningQuestion.opening(it) }.filterIsInstance<Opening.OttoAsks>().map { it.question } +
            ClipKind.entries.flatMap { PlaceholderClips.variants(it) }.map { it.words } +
            listOf(AdapterPicks.spoken, AdapterPicks.CLONES)

    @Test
    fun noFixedTextOttoSaysOrIsToldNamesHimInTheThirdPerson() {
        val texts = setupAnswers + portAnswers + consultAnswers + toolTexts + factTexts + spokenLines
        assertEquals(emptyList(), texts.filter { nameAlone.containsMatchIn(it) })
    }

    @Test
    fun noFixedLineOttoSpeaksHoldsAPhraseCodeHearsAsAnAskOrAYes() {
        val greetings = cars.flatMap { SpokenGreetings.fitting(OpeningQuestion.opening(it)) }
        assertTrue(greetings.isNotEmpty())
        assertEquals(emptyList(), (spokenLines + greetings).filter { ConsultPhrases.asksForADeeperLook(it) || ConsultPhrases.isPlainYes(it) })
    }

    private val logServiceCalls: List<Map<String, String>> = listOf(
        mapOf("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "61500"),
        mapOf("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "164000"),
        mapOf("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "2000000"),
        mapOf("item" to "tire_rotation", "months_ago" to "0"),
        mapOf("item" to "brake_pads", "months_ago" to "72"),
        mapOf("item" to "brake_pads", "done_on" to "2016-03-01", "confirmed" to "true"),
        mapOf("item" to "brake_pads", "not_known" to "true"),
        mapOf("item" to "wipers", "done_on" to "next week"),
        mapOf("mileage_miles" to "61500"),
        mapOf("item" to "oil_change"),
    )

    private suspend fun logServiceReplies(): List<String> {
        val lastWeek = OdometerReading(Miles(64_000), now - 7.days, OdometerSource.Car)
        val books = listOf(RecordingBook(last = lastWeek) to RecordingMaintenance(), RecordingBook() to RecordingMaintenance(Logged.NoCar))
        return books.flatMap { (details, maintenance) ->
            logServiceCalls.map { arguments ->
                OttoTool.answer(ModelEvent.ToolCall("log_service", arguments), toolPorts(book = details, maintenance = maintenance), Units.UsCustomary, now)
            }
        }
    }

    @Test
    fun noLogServiceReplyNamesHimInTheThirdPerson() = runTest {
        val replies = logServiceReplies()
        assertEquals(logServiceCalls.size * 2, replies.size)
        assertEquals(emptyList(), replies.filter { nameAlone.containsMatchIn(it) })
    }

    @Test
    fun theFactsScannedIncludeTheMaintenanceLogAndTheQuickCheck() {
        assertTrue(factTexts.any { "- Maintenance log, newest first:" in it })
        assertTrue(factTexts.any { "- Maintenance quick check still to ask:" in it && "adapter offer" in it })
    }

    @Test
    fun theInstructionsNameHimOnlyToSayWhoHeIs() {
        for (units in Units.entries) {
            val instructions = OttoBrief.instructions(units)
            assertTrue(instructions.startsWith("You are Otto,"), instructions)
            assertEquals(1, nameAlone.findAll(instructions).count(), instructions)
        }
    }

    @Test
    fun theInstructionsTellHimToSpeakOfHimselfAsIAndMe() {
        assertTrue("Speak of yourself as I and me" in OttoBrief.instructions(Units.UsCustomary))
    }
}
