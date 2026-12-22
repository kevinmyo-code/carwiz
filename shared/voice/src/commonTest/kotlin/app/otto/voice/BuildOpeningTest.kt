package app.otto.voice

import app.otto.model.Build
import app.otto.model.BuildFacts
import app.otto.model.Engine
import app.otto.model.EngineForm
import app.otto.model.Induction
import app.otto.model.Plant
import app.otto.model.RepairKind
import app.otto.model.UserName
import kotlin.test.Test
import kotlin.test.assertEquals

class BuildOpeningTest {
    private val sam = UserName.Known("Sam")
    private val v6 = Engine.Combustion(3.5, 6)
    private val dearborn = Plant("Dearborn", "Michigan", "United States")
    private val f150 = BuildFacts("F-150", v6, Build(plant = dearborn, horsepower = 365, engineForm = EngineForm.V))

    private fun CarSnapshot.Scanned.owedFacts(facts: BuildFacts = f150) = copy(setup = setup.copy(buildToTell = facts))

    private fun line(car: CarSnapshot, name: UserName? = sam, recall: Recall = Recall.Known.Nothing): String =
        SpokenGreetings.followUps(OpeningQuestion.opening(car, name, recall)).single()

    private fun factsOf(facts: BuildFacts): String = line(gtiWithACatalystCode.copy(codes = null).owedFacts(facts), UserName.Declined).removeSuffix(" Want me to check its recalls?")

    @Test
    fun ottoTellsTheFactsTheLastScanAndThenOffersTheRecalls() {
        assertEquals(
            "Sam, I looked up your F-150. It was built in Dearborn, Michigan, and its 3.5 liter V6 made 365 horsepower when it was new. " +
                "Your last scan found no trouble codes. Want me to check its recalls?",
            line(gtiClearAfterARepair.owedFacts()),
        )
    }

    @Test
    fun ottoCountsEachCodeOnceAndSaysNothingWhenTheCodesWereNotRead() {
        fun said(car: CarSnapshot.Scanned) = line(car.owedFacts()).substringAfter("when it was new. ")
        assertEquals("Your last scan found 1 trouble code. Want me to check its recalls?", said(gtiWithACatalystCode))
        assertEquals("Your last scan found 1 trouble code. Want me to check its recalls?", said(gtiWithTheSameCodeTwice))
        assertEquals("Your last scan found 2 trouble codes. Want me to check its recalls?", said(civicWithTwoCodes))
        assertEquals("Want me to check its recalls?", said(gtiWithACatalystCode.copy(codes = null)))
    }

    @Test
    fun aBmwThatStoresItsOwnCodesIsNeverSaidToHaveNone() {
        val bmw = gtiClearAfterARepair.copy(bmwCodes = BmwEngineCodes.Read(listOf(CarCode("2A82", "VANOS intake"))))
        assertEquals("Want me to check its recalls?", line(bmw.owedFacts()).substringAfter("when it was new. "))
    }

    @Test
    fun eachMissingFactLeavesAWholeSentence() {
        val turbo = Engine.Combustion(2.0, 4, induction = Induction.Turbocharged)
        val cases = listOf(
            BuildFacts("GTI", turbo, Build(plant = Plant("Puebla", null, "Mexico"))) to "I looked up your GTI. It was built in Puebla, Mexico, and it came with the 2.0 liter turbo 4-cylinder engine.",
            BuildFacts("Leaf", null, Build(plant = Plant("Smyrna", "Tennessee", "United States"))) to "I looked up your Leaf. It was built in Smyrna, Tennessee.",
            BuildFacts("GTI", turbo, Build(horsepower = 228)) to "I looked up your GTI. Its 2.0 liter turbo 4-cylinder engine made 228 horsepower when it was new.",
            BuildFacts(null, null, Build(horsepower = 228)) to "I looked up your car. It made 228 horsepower when it was new.",
        )
        assertEquals(cases.map { it.second }, cases.map { factsOf(it.first) })
    }

    @Test
    fun theSetupQuestionAndThenTheMemoryQuestionTakeThePlaceOfTheRecallOffer() {
        val shaking = Recall.Known(emptyList(), mapOf(gtiId to CarRecall(emptyList(), emptyList(), emptyList(), "Is it still shaking?")), emptyList())
        val owed = gtiWithACatalystCode.owedFacts()
        fun asked(name: UserName?) = line(owed, name, shaking).substringAfter("trouble code. ")
        assertEquals("Before we start, what should I call you?", asked(UserName.NotAsked))
        assertEquals("Is it still shaking?", asked(sam))
    }

    @Test
    fun aRepairToAskAboutLeavesTheFactsForALaterCall() {
        val repaired = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(repairToAsk = RepairDone(RepairKind.IgnitionCoil), buildToTell = f150))
        assertEquals("Sam, did the ignition coil fix it?", line(repaired))
    }
}
