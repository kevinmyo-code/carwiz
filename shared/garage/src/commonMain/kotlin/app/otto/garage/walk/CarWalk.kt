package app.otto.garage.walk

import app.otto.garage.CarSide

private const val WIDEST_GAP_ALLOWED = 2
private const val SLOTS_THAT_NAME_A_SIDE = 2

internal class SlotGap(val first: Int, val length: Int) {
    val last: Int get() = (first + length - 1).mod(SLOTS)
    val slots: List<Int> get() = List(length) { (first + it).mod(SLOTS) }
}

data class CarWalk(private val taken: Map<WalkRing, Set<Int>> = emptyMap()) {
    val photos: Int get() = taken.values.sumOf { it.size }

    val nextRing: WalkRing? get() = WalkRing.entries.firstOrNull { !isRound(it) }

    fun slots(ring: WalkRing): Set<Int> = taken[ring].orEmpty()

    fun with(ring: WalkRing, slot: Int): CarWalk = CarWalk(taken + (ring to slots(ring) + slot))

    fun isRound(ring: WalkRing): Boolean = wideGaps(ring).isEmpty()

    fun missing(ring: WalkRing): Set<CarSide> = wideGaps(ring)
        .flatMap { gap -> gap.slots.groupingBy(::sideAt).eachCount().filterValues { it >= SLOTS_THAT_NAME_A_SIDE }.keys }
        .toSet()

    internal fun wideGaps(ring: WalkRing): List<SlotGap> {
        val filled = slots(ring)
        if (filled.isEmpty()) return listOf(SlotGap(0, SLOTS))
        val open = { slot: Int -> slot.mod(SLOTS) !in filled }
        return (0 until SLOTS)
            .filter { open(it) && !open(it - 1) }
            .map { first -> SlotGap(first, generateSequence(first) { it + 1 }.takeWhile(open).count()) }
            .filter { it.length > WIDEST_GAP_ALLOWED }
    }
}
