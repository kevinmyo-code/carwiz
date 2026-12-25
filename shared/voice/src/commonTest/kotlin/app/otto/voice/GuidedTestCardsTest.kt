package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.EngineDrawing
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.LeakSpot
import app.otto.model.LeakZone
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GuidedTestCardsTest {
    private val warm = TestStep.WarmUp(Amount(158.0, "°F", 0))
    private val idle = TestStep.Idle(belowRpm = 1000, seconds = 10)
    private val hold = TestStep.ParkedRev(fromRpm = 2200, toRpm = 2800, seconds = 10)
    private val trims = GuidedTest("fuel trims at idle and at a parked rpm hold", listOf(warm, idle, hold), TestRun.StepsLeft(listOf(idle, hold)))
    private val n52 = LeakMap(
        "BMW N52",
        EngineDrawing(EnginePlan(EngineLayout.Inline6, EngineMount.Lengthwise), ofThisCar = true),
        listOf(
            LeakSpot("Crankcase vent diaphragm", LeakZone.CrankcaseVent, "Loosen the oil cap at idle."),
            LeakSpot("Intake boots", LeakZone.AirIntakeBoot, "Squeeze the boots."),
            LeakSpot("DISA valve seals", LeakZone.IntakeRunnerValve, "Spray carb cleaner around it."),
        ),
        listOf("https://bmwinsights.com/bmw-n52-rough-idle-causes/", "https://www.bmwinsights.com/bmw-n52-pcv-failure-symptoms/"),
    )
    private val anyEngine = n52.copy(title = "Any engine", drawing = EngineDrawing(EnginePlan.typical(EngineLayout.Inline4), ofThisCar = false))
    private val gti = CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode))

    private fun lean(test: GuidedTest?, leaks: LeakMap? = null) = PlaybookFacts(
        code = "P0171",
        meaning = "System Too Lean Bank 1",
        alsoCovers = listOf("P0174"),
        causes = listOf("a vacuum leak"),
        fix = "Find the leak first.",
        costLowUsd = 20,
        costHighUsd = 900,
        test = test,
        leaks = leaks,
    )

    private suspend fun cardsFor(playbook: PlaybookFacts): List<CallCard> = OttoTool.answer(
        ModelEvent.ToolCall(OttoTool.CodePlaybook.toolName, mapOf(OttoTool.CODE_ARGUMENT to "P0171")),
        toolPorts(playbooks = FakeCodePlaybooks { PlaybookLookup.Found(playbook) }),
        Units.UsCustomary,
        Instant.DISTANT_PAST,
        TimeZone.UTC,
    ).cards

    private fun leaksOf(details: CarDetails): LeakMap = if (details.make == "VOLKSWAGEN") n52 else anyEngine

    @Test
    fun aPlaybookWithATestCarriesItsGuidedTestCard() = runTest {
        assertEquals(listOf<CallCard>(CallCard.GuidedTest("P0171", trims)), cardsFor(lean(trims)))
    }

    @Test
    fun aPlaybookThatNamesAVacuumLeakAlsoCarriesTheLeakCardBehindTheTest() = runTest {
        assertEquals(listOf(CallCard.LeakHunt(n52), CallCard.GuidedTest("P0171", trims)), cardsFor(lean(trims, n52)))
    }

    @Test
    fun aPlaybookWithNoTestAndNoLeakListsItsLikelyCauses() = runTest {
        val lines = listOf(CardLine.Point("A vacuum leak", number = 1), CardLine.Fact("Cost at a shop", "$20 to $900"))
        assertEquals(listOf<CallCard>(CallCard.Facts(FactTopic.Causes, "P0171: System Too Lean Bank 1", lines, "Find the leak first.")), cardsFor(lean(test = null)))
    }

    @Test
    fun theSecondLookUpOfACodeReplacesItsTestCardInPlace() {
        val cards = CallCards()
        cards.toolShowed(CallCard.LeakHunt(n52), gti.owner)
        cards.toolShowed(CallCard.GuidedTest("P0171", trims), gti.owner)
        val done = trims.copy(outcome = TestRun.Verdict(listOf(BankVerdict(1, "vacuum leak likely.", emptyList()))))
        cards.toolShowed(CallCard.LeakHunt(n52), gti.owner)
        cards.toolShowed(CallCard.GuidedTest("P0171", done), gti.owner)
        assertEquals(listOf(CallCard.LeakHunt(n52), CallCard.GuidedTest("P0171", done)), cards.deck.value.cards)
        assertEquals(CallCard.GuidedTest("P0171", done), cards.deck.value.shown)
    }

    @Test
    fun stepsLeftMarksOnlyTheStepsTheLiveDataHasShown() {
        val look = GuidedTestLook.of(trims)
        assertEquals(listOf("Warm up" to true, "Idle, parked" to false, "Hold the revs, parked" to false), look.steps.map { it.title to it.done })
        assertEquals(listOf("Coolant at least 158 °F", "Below 1000 rpm for 10 s", "2200 to 2800 rpm for 10 s"), look.steps.map { it.detail })
        assertEquals(listOf("Say when you have done the steps."), look.result)
    }

    @Test
    fun aVerdictMarksEveryStepDoneAndGivesEachBank() {
        val verdict = TestRun.Verdict(listOf(BankVerdict(1, "vacuum leak likely.", emptyList()), BankVerdict(2, "no lean problem.", emptyList())))
        val look = GuidedTestLook.of(trims.copy(outcome = verdict))
        assertEquals(listOf(true, true, true), look.steps.map { it.done })
        assertEquals(listOf("Bank 1: vacuum leak likely.", "Bank 2: no lean problem."), look.result)
    }

    @Test
    fun aColdEngineOrATestThatCannotRunMarksNothingDoneAndSaysWhy() {
        val cold = GuidedTestLook.of(trims.copy(outcome = TestRun.NotWarm(Amount(113.0, "°F", 0), Amount(158.0, "°F", 0))))
        assertEquals(listOf(false, false, false), cold.steps.map { it.done })
        assertEquals(listOf("The coolant reads 113 °F. The test needs 158 °F."), cold.result)
        val unplugged = GuidedTestLook.of(trims.copy(outcome = TestRun.CannotRun("the adapter is not connected")))
        assertEquals(listOf("The test cannot run: the adapter is not connected."), unplugged.result)
    }

    @Test
    fun askingWhereTheVacuumLeakIsShowsTheLeakCardForTheCarsEngine() {
        val cards = CallCards()
        cards.userSaid("Where would a vacuum leak be on this thing?", gti, Units.UsCustomary, ::leaksOf)
        assertEquals(CallCard.LeakHunt(n52), cards.deck.value.shown)
    }

    @Test
    fun askingAboutAHissOnACarWithNoDetailsShowsTheSpotsForAnyEngine() {
        val cards = CallCards()
        cards.userSaid("There's a hissing sound under the hood.", CarOnCall(CarSnapshot.NoCar, CardOwner.NoCar), Units.UsCustomary, ::leaksOf)
        assertEquals(CallCard.LeakHunt(anyEngine), cards.deck.value.shown)
    }

    @Test
    fun otherWordsShowNoLeakCard() {
        val cards = CallCards()
        cards.userSaid("The oil looks low.", gti, Units.UsCustomary, ::leaksOf)
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun aMoveToAnotherCarDropsTheTestAndLeakCards() {
        val cards = CallCards()
        cards.toolShowed(CallCard.LeakHunt(n52), gti.owner)
        cards.toolShowed(CallCard.GuidedTest("P0171", trims), gti.owner)
        cards.toolShowed(CallCard.TroubleCode("P0300", "Random misfire"), CardOwner.Guest(1))
        assertEquals(listOf("P0300"), cards.deck.value.cards.map { it.subject })
    }

    @Test
    fun theLeakCardNamesTheSitesItCameFromOnce() {
        assertEquals(listOf("bmwinsights.com"), n52.sites)
    }
}
