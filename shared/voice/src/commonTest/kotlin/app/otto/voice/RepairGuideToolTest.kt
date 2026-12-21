package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class RepairGuideToolTest {
    private val belt = GuideFacts(
        id = "gti-drive-belt",
        title = "Drive belt and tensioner",
        signs = "A squeal at cold start, or cracks across the ribs",
        difficulty = GuideDifficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("16 mm wrench", "Torx T50"),
        parts = listOf("Drive belt", "Tensioner"),
        steps = listOf("Note the belt routing.", "Release the tensioner and slip the belt off.", "Fit the new belt and release the tensioner."),
        cautions = listOf("Work only on a cold engine with the key out."),
        source = "https://example.com/gti-belt",
    )

    private val coilPacks = belt.copy(
        id = "gti-coil-packs",
        title = "Ignition coil packs",
        signs = "A misfire on one cylinder.",
        difficulty = GuideDifficulty.Easy,
        time = "30 minutes",
        parts = emptyList(),
        cautions = emptyList(),
    )

    private suspend fun answer(guides: RepairGuideBook, car: CarSnapshot = gtiWithACatalystCode, guide: String? = null): String {
        val call = ModelEvent.ToolCall("repair_guide", listOfNotNull(guide?.let { "guide" to it }).toMap())
        return OttoTool.answer(call, toolPorts(guides = guides, car = car), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told
    }

    @Test
    fun withoutAnIdTheGuidesThatFitTheCarAreListedForOttoToMatchTheProblem() = runTest {
        val book = FakeRepairGuideBook(listOf(belt, coilPacks))
        val said = answer(book)
        assertEquals(listOf(gtiWithACatalystCode.details), book.asked)
        assertTrue(said.startsWith("The app's checked repair guides for the 2019 VOLKSWAGEN Golf GTI."), said)
        assertTrue("call repair_guide again with that guide's id" in said, said)
        assertTrue(
            "- gti-drive-belt: Drive belt and tensioner. Signs: A squeal at cold start, or cracks across the ribs. Difficulty: moderate. Time: 1 to 2 hours." in said,
            said,
        )
        assertTrue("- gti-coil-packs: Ignition coil packs. Signs: A misfire on one cylinder. Difficulty: easy. Time: 30 minutes." in said, said)
        assertTrue("Steps:" !in said, said)
    }

    @Test
    fun aCarWithNoGuideIsToldSoAndGeneralStepsComeWithAHedgeAndAPointerToAManual() = runTest {
        val said = answer(FakeRepairGuideBook(emptyList()))
        assertTrue(said.startsWith("The app has no checked repair guide for the 2019 VOLKSWAGEN Golf GTI. Say so."), said)
        assertTrue("say they are general and not checked for this car" in said, said)
        assertTrue("a shop manual for the car or a mechanic" in said, said)
    }

    @Test
    fun anIdGivesTheFullGuideWithNumberedStepsAndHowToWalkTheUserThroughIt() = runTest {
        assertEquals(
            listOf(
                "The app's checked repair guide for the 2019 VOLKSWAGEN Golf GTI: Drive belt and tensioner.",
                "Signs: A squeal at cold start, or cracks across the ribs.",
                "Difficulty: moderate. Time: 1 to 2 hours.",
                "Tools: 16 mm wrench, Torx T50.",
                "Parts: Drive belt, Tensioner.",
                "Cautions:",
                "- Work only on a cold engine with the key out.",
                "Steps:",
                "1. Note the belt routing.",
                "2. Release the tensioner and slip the belt off.",
                "3. Fit the new belt and release the tensioner.",
                "Source: https://example.com/gti-belt",
            ),
            answer(FakeRepairGuideBook(listOf(belt, coilPacks)), guide = " gti-drive-belt ").lines().dropLast(1),
        )
    }

    @Test
    fun theFullGuideAsksForTheCautionsAndToolsFirstThenOneStepAtATime() = runTest {
        val howTo = answer(FakeRepairGuideBook(listOf(belt)), guide = "gti-drive-belt").lines().last()
        assertTrue(howTo.startsWith("How to guide it: first say the cautions, then the tools and parts"), howTo)
        assertTrue("give one step at a time" in howTo && "wait for the user to say they are done before you give the next step" in howTo, howTo)
        assertTrue("Never read the source link aloud." in howTo, howTo)
        assertTrue("engine only outdoors, never in a garage" in howTo, howTo)
    }

    @Test
    fun aGuideWithNoPartsOrCautionsSaysSo() = runTest {
        val said = answer(FakeRepairGuideBook(listOf(coilPacks)), guide = "gti-coil-packs")
        assertTrue("Parts: none." in said, said)
        assertTrue("Cautions:" !in said, said)
    }

    @Test
    fun anUnknownIdIsNamedAndTheListIsGiven() = runTest {
        val said = answer(FakeRepairGuideBook(listOf(belt)), guide = "gti-water-pump")
        assertTrue(said.startsWith("No guide with the id \"gti-water-pump\" fits the 2019 VOLKSWAGEN Golf GTI.\nThe app's checked repair guides"), said)
        assertTrue("- gti-drive-belt: Drive belt and tensioner." in said, said)
    }

    @Test
    fun aCarWithoutItsMakeModelOrYearIsNotLookedUp() = runTest {
        val noYear = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(details = CarDetails("VOLKSWAGEN", "Golf GTI", null, null, null)))
        val said = answer(NoRepairGuides, noYear, guide = "gti-drive-belt")
        assertTrue(said.startsWith("No guides looked up: the car's year is not known yet. Ask for it and save it with save_car_details"), said)
        assertTrue("then call repair_guide again" in said, said)
        assertTrue(answer(NoRepairGuides, CarSnapshot.NoCar).startsWith("No guides looked up: the car's make, model, and year are not known yet."))
    }
}
