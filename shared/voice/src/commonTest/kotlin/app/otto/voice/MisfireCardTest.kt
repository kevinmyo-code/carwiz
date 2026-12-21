package app.otto.voice

import app.otto.model.CylinderOrder
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.IgnitionCoils
import app.otto.model.MisfireSpot
import app.otto.model.NumberedEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MisfireCardTest {
    private val k24 = known("Honda K20 or K24", EnginePlan(EngineLayout.Inline4, EngineMount.Crosswise))
    private val jeep = known("Jeep 4.0", EnginePlan(EngineLayout.Inline6, EngineMount.Lengthwise, coils = IgnitionCoils.Shared, crossflow = false))
    private val coyote = known("Ford 5.0 Coyote", EnginePlan(EngineLayout.V8, EngineMount.Lengthwise))
    private val onTwo = MisfireMap("P0302", MisfireSpot.One(2), k24, MisfireCount(CountSpan.ThisDrive, mapOf(1 to 0, 2 to 214, 3 to 0, 4 to 0)))
    private val movedToThree = MisfireMap("P0303", MisfireSpot.Moved(2, 3), k24, MisfireCount(CountSpan.ThisDrive, mapOf(1 to 0, 2 to 0, 3 to 96, 4 to 0)))
    private val idle = TestStep.Idle(belowRpm = 1000, seconds = 30)

    private fun known(name: String, plan: EnginePlan) = MisfireEngine.Known(name, NumberedEngine(plan, CylinderOrder.BankByBank))

    private fun playbook(map: MisfireMap?, outcome: TestRun) = PlaybookFacts(
        code = "P0302",
        meaning = "Cylinder 2 misfire detected",
        alsoCovers = emptyList(),
        causes = listOf("a failing ignition coil"),
        fix = "Swap that cylinder's coil.",
        costLowUsd = 100,
        costHighUsd = 2_000,
        test = GuidedTest("misfires", listOf(idle), outcome),
        misfire = map,
    )

    private fun cards(map: MisfireMap?, outcome: TestRun): List<String> =
        PlaybookReport.answer(PlaybookLookup.Found(playbook(map, outcome))).cards.map { checkNotNull(it::class.simpleName) }

    private fun labels(map: MisfireMap): List<SketchMark.Label> = MisfireSketch.of(map).marks.filterIsInstance<SketchMark.Label>()

    private fun numberAt(map: MisfireMap, cylinder: Int): SketchPoint = labels(map).first { it.text == "$cylinder" }.center

    @Test
    fun theCardNamesTheCylinderAndTheSwapStepByStep() {
        val look = MisfireLook.of(onTwo)
        assertEquals("Cylinder 2 is misfiring", look.heading)
        assertEquals("Misfires this drive. Cylinder 1 is at the belt end.", look.caption)
        assertEquals(listOf(1 to "Swap the coils on 2 and 3", 2 to "Clear the code, then drive", 3 to "Scan again"), look.steps.map { it.number to it.title })
    }

    @Test
    fun aMoveBlamesTheCoilOnlyIfTheUserSwappedThem() {
        val look = MisfireLook.of(movedToThree)
        assertEquals("The misfire moved from 2 to 3", look.heading)
        assertEquals(listOf(MisfireStep(null, "If you swapped those coils, the coil is bad", "Replace the coil that is now on cylinder 3.")), look.steps)
    }

    @Test
    fun aCodeThatCameBackAsksIfTheCoilsWereSwapped() {
        val look = MisfireLook.of(onTwo.copy(spot = MisfireSpot.One(2, cameBack = true)))
        assertEquals(listOf("Already swapped the coils on 2 and 3?", "Not yet?"), look.steps.map { it.title })
    }

    @Test
    fun anEngineThatSharesItsCoilsNeverOffersASwap() {
        listOf(MisfireSpot.One(2), MisfireSpot.One(2, cameBack = true), MisfireSpot.Moved(2, 3)).forEach { spot ->
            val map = MisfireMap("P0302", spot, jeep, counts = null)
            assertFalse(MisfireLook.of(map).steps.any { "Swap the coils" in it.title || "coil is bad" in it.title }, "$spot")
            assertTrue(MisfireCardFacts.lines(map).any { "never suggest swapping" in it }, "$spot")
            assertEquals(emptyList(), MisfireSketch.of(map).marks.filterIsInstance<SketchMark.Fill>(), "$spot")
        }
    }

    @Test
    fun anUnknownEngineGetsANumberedRowThatSaysItIsNoMap() {
        val map = MisfireMap("P0305", MisfireSpot.One(5), MisfireEngine.Unmapped(6), counts = null)
        assertEquals("Numbered in order, not a map of your engine.", MisfireLook.of(map).caption)
        assertEquals((1..6).map { "$it" }, labels(map).map { it.text })
        assertTrue(MisfireCardFacts.lines(map).any { "Do not say where a cylinder sits" in it })
    }

    @Test
    fun aRowOfUnknownLengthStillReachesTheNamedCylinder() {
        assertEquals((1..8).map { "$it" }, labels(MisfireMap("P0308", MisfireSpot.One(8), MisfireEngine.Unmapped(cylinders = null), counts = null)).map { it.text })
    }

    @Test
    fun cylinderOneSitsAtThePassengerSideOfACrosswiseEngine() {
        val across = (1..4).map { numberAt(onTwo, it).x }
        assertEquals(across.sortedDescending(), across)
    }

    @Test
    fun aLengthwiseV8PutsOneToFourOnThePassengerSideFromTheFront() {
        val map = MisfireMap("P0302", MisfireSpot.One(2), coyote, counts = null)
        assertTrue((1..4).all { numberAt(map, it).x > 0.5 } && (5..8).all { numberAt(map, it).x < 0.5 })
        val down = (1..4).map { numberAt(map, it).y }
        assertEquals(down.sorted(), down)
    }

    @Test
    fun everyMarkStaysInsideTheSketchEvenWithALongCount() {
        listOf(k24, jeep, coyote, known("V6", EnginePlan(EngineLayout.V6, EngineMount.Crosswise)), MisfireEngine.Unmapped(8)).forEach { engine ->
            listOf(7, 214, 1_214, 65_535).forEach { misfires ->
                val sketch = MisfireSketch.of(MisfireMap("P0302", MisfireSpot.One(2), engine, MisfireCount(CountSpan.ThisDrive, mapOf(1 to 0, 2 to misfires))))
                sketch.marks.filterIsInstance<SketchMark.Slab>().forEach { slab ->
                    assertTrue(slab.from.x >= 0 && slab.to.x <= 1 && slab.from.y >= 0 && slab.to.y <= sketch.height, "$engine $misfires $slab")
                }
            }
        }
    }

    @Test
    fun theTestStaysInFrontUntilItIsDoneAndThenTheCylinderTakesOver() {
        assertEquals(listOf("Misfire", "GuidedTest"), cards(onTwo, TestRun.StepsLeft(listOf(idle))))
        assertEquals(listOf("GuidedTest", "Misfire"), cards(onTwo, TestRun.Verdict(emptyList())))
        assertEquals(listOf("GuidedTest", "Misfire"), cards(onTwo, TestRun.CannotRun("the adapter is not connected")))
        assertEquals(listOf("GuidedTest", "Misfire"), cards(movedToThree, TestRun.StepsLeft(listOf(idle))))
    }

    @Test
    fun theMoveReplacesTheFirstCardInPlace() {
        val deck = CardDeck.Empty.showing(CallCard.Misfire(onTwo)).showing(CallCard.Misfire(movedToThree))
        assertEquals(listOf<CallCard>(CallCard.Misfire(movedToThree)), deck.cards)
    }

    @Test
    fun ottoHearsWhichCoilsTheCardSwapsAndWhereTheCylinderSits() {
        assertEquals(
            listOf(
                "The phone shows a card with the cylinders numbered. It marks cylinder 2. Cylinder 2 is number 2 back from the belt end, on the car's passenger side.",
                "The card shows swapping the coils on cylinders 2 and 3. If you suggest the swap, name that pair.",
            ),
            MisfireCardFacts.lines(onTwo),
        )
        assertTrue(MisfireCardFacts.lines(movedToThree).last().startsWith("Ask if the user swapped the coils on cylinders 2 and 3."))
    }
}
