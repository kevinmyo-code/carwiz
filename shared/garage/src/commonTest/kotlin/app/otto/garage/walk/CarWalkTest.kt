package app.otto.garage.walk

import app.otto.garage.CarSide
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CarWalkTest {
    private val everySlot = 0 until SLOTS

    private fun missingWithout(vararg slots: Int): Set<CarSide> = walkWith(WalkRing.Eye, everySlot - slots.toSet()).missing(WalkRing.Eye)

    @Test
    fun aNewWalkIsMissingEverySideOfEveryRing() {
        for (ring in WalkRing.entries) assertEquals(CarSide.entries.toSet(), CarWalk().missing(ring))
        assertEquals(WalkRing.Low, CarWalk().nextRing)
        assertEquals(0, CarWalk().photos)
    }

    @Test
    fun aRingIsRoundWithNoGapLongerThanTwoSlots() {
        assertTrue(walkWith(WalkRing.Low, everySlot step 3).isRound(WalkRing.Low))
        assertFalse(walkWith(WalkRing.Low, everySlot step 4).isRound(WalkRing.Low))
        assertEquals(emptySet(), missingWithout(9, 10))
    }

    @Test
    fun aGapIsNamedByTheSideItIsOn() {
        assertEquals(setOf(CarSide.Front), missingWithout(35, 0, 1))
        assertEquals(setOf(CarSide.Passenger), missingWithout(8, 9, 10))
        assertEquals(setOf(CarSide.Back), missingWithout(17, 18, 19))
        assertEquals(setOf(CarSide.Driver), missingWithout(26, 27, 28))
        assertEquals(setOf(CarSide.Passenger), missingWithout(4, 5, 6))
        assertEquals(setOf(CarSide.Front, CarSide.Driver), missingWithout(31, 30, 32, 33))
    }

    @Test
    fun theNextRingIsTheFirstOneThatIsNotRound() {
        assertEquals(WalkRing.Eye, roundOn(WalkRing.Low, WalkRing.High).nextRing)
        assertEquals(null, roundOn(*WalkRing.entries.toTypedArray()).nextRing)
        assertEquals(108, roundOn(*WalkRing.entries.toTypedArray()).photos)
    }
}
