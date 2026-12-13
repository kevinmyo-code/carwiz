package app.otto.voice

import app.otto.model.Units
import app.otto.voice.demo.PlaceholderClips
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FirstPersonTest {
    private val nameAlone = Regex("\\bOtto\\b")
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())
    private val adapters = listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before, AdapterSeen.ConnectedNow("OBDLink CX"), AdapterSeen.ConnectedNow(null))
    private val cars = listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode)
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

    private val knownIssuesAnswers: List<String> = listOf(
        KnowledgeLookup.Found(m3Pack),
        KnowledgeLookup.Found(m3Pack.copy(match = NameMatch.Family, stale = true, recalls = listOf(airBagRecall.copy(parkIt = true, parkOutside = true, overTheAir = true)))),
        KnowledgeLookup.NotMatched,
        KnowledgeLookup.Unavailable("the backend could not be reached"),
    ).map { KnownIssuesReport.of(m3, it) } + KnownIssuesReport.notLookedUp(gtiNotSetUp.setup.details) + KnownIssuesReport.stillLooking(m3)

    private val toolTexts: List<String> = OttoTool.entries.flatMap { tool ->
        listOf(tool.description) + Units.entries.flatMap { units -> tool.parameters(units).map { it.description } }
    }

    private val factTexts: List<String> = Units.entries.flatMap { units ->
        cars.flatMap { car -> adapters.map { OttoBrief.facts(car, it, nothingRemembered, units) } }
    }

    private val spokenLines: List<String> =
        listOf(OttoBrief.CHECKING_THE_CAR, OttoBrief.TOOL_GAVE_NO_ANSWER, OttoBrief.PHOTO_SHOWN_EARLIER) +
            cars.map { OpeningQuestion.opening(it) }.filterIsInstance<Opening.OttoAsks>().map { it.question } +
            ClipKind.entries.flatMap { PlaceholderClips.variants(it) }.map { it.words } +
            listOf(AdapterPicks.spoken, AdapterPicks.CLONES)

    @Test
    fun noFixedTextOttoSaysOrIsToldNamesHimInTheThirdPerson() {
        val texts = setupAnswers + portAnswers + knownIssuesAnswers + toolTexts + factTexts + spokenLines
        assertEquals(emptyList(), texts.filter { nameAlone.containsMatchIn(it) })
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
