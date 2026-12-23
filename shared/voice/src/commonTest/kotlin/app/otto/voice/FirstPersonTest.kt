package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.model.UserName
import app.otto.voice.demo.PlaceholderClips
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class FirstPersonTest {
    private val nameAlone = Regex("\\bOtto\\b")
    private val nothingRemembered = Recall.Known.Nothing
    private val adapters = listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before, AdapterSeen.ConnectedNow("OBDLink CX"), AdapterSeen.ConnectedNow(null))
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val loggedServices = listOf(
        ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call),
        ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(0, now), null, EntrySource.App),
        ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.About(3, now), null, EntrySource.Call),
    )
    private val gtiWithALog = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(log = loggedServices, quickCheck = ServiceItem.entries))
    private val gtiNotSetUpWithAQuickCheck = gtiNotSetUp.copy(setup = gtiNotSetUp.setup.copy(log = loggedServices, quickCheck = ServiceItem.entries))
    private val cars = listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode, gtiWithALog, gtiNotSetUpWithAQuickCheck, civicWithTwoCodes)

    private val factTexts: List<String> = Units.entries.flatMap { units ->
        cars.flatMap { car -> adapters.map { OttoBrief.facts(car, it, issuesNotLookedUp, nothingRemembered, units, TimeZone.UTC) } }
    }

    private val names = listOf(UserName.NotAsked, UserName.Declined, UserName.Known("Sam"), null)

    private val spokenLines: List<String> =
        OttoBrief.CHECKING_THE_CAR + listOf(OttoBrief.ON_IT, OttoBrief.LOOKING_INTO_IT, OttoBrief.DEEPER_LOOK_FAILED, OttoBrief.DEEPER_LOOK_OFFER, OttoBrief.FEEDBACK_SENT, OttoBrief.FEEDBACK_NOT_SENT, OttoBrief.TOOL_GAVE_NO_ANSWER, OttoBrief.PHOTO_SHOWN_EARLIER) +
            cars.flatMap { car -> names.map { OpeningQuestion.opening(car, it) } }.filterIsInstance<Opening.OttoAsks>().map { it.question } +
            ClipKind.entries.flatMap { PlaceholderClips.variants(it) }.map { it.words } +
            listOf(AdapterPicks.spoken, AdapterPicks.CLONES) +
            SaveLine.entries.flatMap { line -> line.wordings.flatMap { listOf(it.said("oil change", opened = true), it.said("oil change", opened = false)) } }

    @Test
    fun noCarFactsTheModelIsGivenNameHimInTheThirdPerson() {
        assertEquals(emptyList(), factTexts.filter { nameAlone.containsMatchIn(it) })
    }

    @Test
    fun noFixedLineOttoSpeaksHoldsAPhraseCodeHearsAsAnAskOrAYes() {
        val greetings = SpokenGreetings.pickups + cars.flatMap { car -> names.flatMap { SpokenGreetings.followUps(OpeningQuestion.opening(car, it)).map { line -> line.words } } }
        assertTrue(greetings.isNotEmpty())
        assertEquals(emptyList(), (spokenLines + greetings).filter { ConsultPhrases.mentionsADeeperLook(it) || ConsultPhrases.isPlainYes(it) })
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
                OttoTool.answer(ModelEvent.ToolCall("log_service", arguments), toolPorts(book = details, maintenance = maintenance), Units.UsCustomary, now, TimeZone.UTC).told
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
        assertTrue(factTexts.any { "- Maintenance log, newest first, each with its entry number:" in it })
        assertTrue(factTexts.any { "- Maintenance quick check still to ask:" in it && "adapter offer" in it })
    }

    @Test
    fun theInstructionsNameHimOnlyToSayWhoHeIs() {
        for (units in Units.entries) {
            val instructions = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, units)).text
            assertTrue(instructions.startsWith("You are Otto,"), instructions)
            assertEquals(1, nameAlone.findAll(instructions).count(), instructions)
        }
    }

    @Test
    fun theInstructionsTellHimToSpeakOfHimselfAsIAndMe() {
        assertTrue("Speak of yourself as I and me" in OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)).text)
    }
}
