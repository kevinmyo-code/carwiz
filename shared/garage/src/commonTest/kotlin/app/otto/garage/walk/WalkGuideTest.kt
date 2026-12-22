package app.otto.garage.walk

import app.otto.garage.CarSide
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class WalkGuideTest {
    private val everySlot = (0 until SLOTS).toSet()

    private fun hintsOf(walker: WalkWalker) = walker.steps.map { it.second }.filterIsInstance<WalkHint>().toSet()

    @Test
    fun aSteadyWalkFillsEverySlotInEitherDirectionFromAnyHeading() {
        for (start in listOf(0.0, 90.0, 357.0)) {
            for (degrees in listOf(370.0, -370.0)) {
                val walker = WalkWalker(startHeading = start)
                walker.turn(degrees)
                assertEquals(everySlot, walker.taken, "from $start by $degrees")
                assertEquals(WalkStep.RingDone, walker.last)
                assertEquals(SLOTS, walker.takes.size)
                assertEquals(setOf<WalkHint>(WalkHint.KeepWalking), hintsOf(walker))
            }
        }
    }

    @Test
    fun theLastRingEndsTheWholeWalk() {
        val walker = WalkWalker(WalkRing.High, roundOn(WalkRing.Low, WalkRing.Eye))
        walker.turn(370.0)
        assertEquals(WalkStep.AllDone, walker.last)
    }

    @Test
    fun aHighRingFinishedFirstStillLeavesTheOtherRings() {
        val walker = WalkWalker(WalkRing.High)
        walker.turn(370.0)
        assertEquals(WalkStep.RingDone, walker.last)
        assertEquals(WalkRing.Low, walker.guide.walk.nextRing)
    }

    @Test
    fun thePhotosAreAQuarterSecondApart() {
        val walker = WalkWalker()
        walker.turn(200.0, degreesASecond = 19.0)
        val gaps = walker.takes.zipWithNext { (one, _), (next, _) -> next - one }
        assertTrue(gaps.isNotEmpty() && gaps.all { it >= WalkGuide.BETWEEN_PHOTOS }, "$gaps")
    }

    @Test
    fun aBusyCameraTakesNoSecondPhoto() {
        val guide = WalkGuide(CarWalk(), WalkRing.Low, 0.0)
        val busy = WalkMoment(heading = 0.0, pitch = 0.0, turnRate = 0.0, at = 5.seconds, cameraBusy = true)
        assertEquals(WalkHint.KeepWalking, guide.look(busy).step)
        assertEquals(WalkStep.Take(0), guide.look(busy.copy(cameraBusy = false)).step)
    }

    @Test
    fun aFastWalkTakesNothingAndSaysSlowDown() {
        val walker = WalkWalker()
        walker.turn(120.0, degreesASecond = 45.0)
        assertEquals(emptySet(), walker.taken)
        assertEquals(WalkHint.SlowDown, walker.last)
    }

    @Test
    fun aShakeInAStepWaitsForAStillMomentAndSaysNothing() {
        val walker = WalkWalker()
        repeat(200) { walker.look(turnRate = if (it % 10 == 9) 5.0 else 35.0) }
        assertEquals(setOf(0), walker.taken)
        assertEquals(setOf<WalkHint>(WalkHint.KeepWalking), hintsOf(walker))
    }

    @Test
    fun theWrongTiltTakesNothingAndNamesTheWayToTilt() {
        for (ring in WalkRing.entries) {
            val walker = WalkWalker(ring)
            walker.tiltTo(ring.pitch.endInclusive + 1)
            assertEquals(WalkHint.TiltDown, walker.look())
            walker.tiltTo(ring.pitch.start - 1)
            walker.stand(1.seconds)
            assertEquals(WalkHint.TiltUp, walker.last)
            assertEquals(emptyList(), walker.takes)
            walker.tiltTo(ring.pitch.start)
            assertEquals(WalkStep.Take(0), walker.look())
        }
    }

    @Test
    fun aHintStaysLongEnoughToRead() {
        val walker = WalkWalker()
        repeat(200) {
            walker.tiltTo(if (it % 2 == 0) 80.0 else -80.0)
            walker.look()
        }
        val changes = walker.steps.zipWithNext().filter { (one, next) -> one.second != next.second }.map { (_, next) -> next.first }
        assertTrue(changes.size >= 3, "$changes")
        assertTrue(changes.zipWithNext { one, next -> next - one }.all { it >= 800.milliseconds }, "$changes")
    }

    @Test
    fun aSmallGapBehindDoesNotHoldTheRing() {
        val walker = WalkWalker(walk = walkWith(WalkRing.Low, everySlot - setOf(1, 34, 35)))
        walker.turn(-25.0)
        assertEquals(everySlot - 1, walker.taken)
        assertEquals(WalkStep.RingDone, walker.last)
    }

    @Test
    fun aWideGapFarAwaySendsYouTheShortWay() {
        val driverSide = WalkWalker(walk = walkWith(WalkRing.Low, everySlot - (25..29)))
        assertEquals(WalkHint.WalkToGap(CarSide.Driver, WalkWay.Right), driverSide.look())
        val passengerSide = WalkWalker(walk = walkWith(WalkRing.Low, everySlot - (7..11)))
        assertEquals(WalkHint.WalkToGap(CarSide.Passenger, WalkWay.Left), passengerSide.look())
        passengerSide.turn(200.0)
        assertEquals(everySlot, passengerSide.taken)
        assertEquals(WalkStep.RingDone, passengerSide.last)
    }

    @Test
    fun aGapOnOneHandNamesThatHandBeforeYouMove() {
        val walker = WalkWalker(walk = walkWith(WalkRing.Low, 0..23))
        assertEquals(WalkHint.WalkToGap(CarSide.Front, WalkWay.Right), walker.look())
        walker.turn(-140.0)
        assertEquals(everySlot, walker.taken)
    }

    @Test
    fun aWideGapJustBehindTurnsYouBack() {
        val walker = WalkWalker(walk = walkWith(WalkRing.Low, everySlot - (3..5)))
        walker.turn(110.0, degreesASecond = 60.0)
        walker.stand(2.seconds)
        assertEquals(WalkHint.WalkToGap(CarSide.Front, WalkWay.Right), walker.last)
        walker.turn(-90.0)
        assertEquals(everySlot, walker.taken)
    }

    @Test
    fun facingTheNoseTheDriverSideIsOnYourRightHand() {
        val south = 180.0
        val east = 90.0
        val west = 270.0
        val inFrontOfACarThatPointsNorth = WalkGuide(walkWith(WalkRing.Low, everySlot - (25..29) - (7..11)), WalkRing.Low, startHeading = south)
        val lookingAt = { heading: Double, from: WalkGuide -> from.look(WalkMoment(heading, pitch = 0.0, turnRate = 0.0, at = 5.seconds, cameraBusy = false)).step }
        val onTheWestSide = assertIs<WalkStep.Take>(lookingAt(east, inFrontOfACarThatPointsNorth)).slot
        val onTheEastSide = assertIs<WalkStep.Take>(lookingAt(west, inFrontOfACarThatPointsNorth)).slot
        assertEquals(setOf(CarSide.Driver), walkWith(WalkRing.Low, everySlot - (onTheWestSide - 2..onTheWestSide + 2)).missing(WalkRing.Low))
        assertEquals(setOf(CarSide.Passenger), walkWith(WalkRing.Low, everySlot - (onTheEastSide - 2..onTheEastSide + 2)).missing(WalkRing.Low))
    }

    @Test
    fun theNextRingStartsWhereThisOneDid() {
        val walker = WalkWalker(startHeading = 200.0)
        walker.turn(370.0)
        val eye = walker.guide.onRing(WalkRing.Eye)
        assertEquals(10.0, eye.bearing(210.0))
        assertEquals(everySlot, eye.walk.slots(WalkRing.Low))
    }
}
