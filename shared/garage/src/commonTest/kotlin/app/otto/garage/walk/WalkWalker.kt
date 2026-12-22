package app.otto.garage.walk

import kotlin.math.abs
import kotlin.math.sign
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val SENSOR_EVERY = 20.milliseconds
private val PHOTO_TAKES = 120.milliseconds

class WalkWalker(ring: WalkRing = WalkRing.Low, walk: CarWalk = CarWalk(), private val startHeading: Double = 0.0) {
    var guide = WalkGuide(walk, ring, startHeading)
        private set
    var now = Duration.ZERO
        private set
    val steps = mutableListOf<Pair<Duration, WalkStep>>()
    private var bearing = 0.0
    private var pitch = ring.pitch.run { (start + endInclusive) / 2 }
    private var saving: Pair<Int, Duration>? = null

    val last: WalkStep get() = steps.last().second
    val taken: Set<Int> get() = guide.walk.slots(guide.ring)
    val takes: List<Pair<Duration, Int>> get() = steps.mapNotNull { (at, step) -> (step as? WalkStep.Take)?.let { at to it.slot } }

    fun look(turnRate: Double = 0.0): WalkStep {
        saving?.takeIf { (_, savedAt) -> now >= savedAt }?.let { (slot, _) ->
            guide = guide.kept(guide.ring, slot)
            saving = null
        }
        val turn = guide.look(WalkMoment((startHeading + bearing).mod(360.0), pitch, turnRate, now, cameraBusy = saving != null))
        guide = turn.guide
        (turn.step as? WalkStep.Take)?.let { saving = it.slot to now + PHOTO_TAKES }
        steps += now to turn.step
        now += SENSOR_EVERY
        return turn.step
    }

    fun turn(degrees: Double, degreesASecond: Double = 9.0) {
        val step = sign(degrees) * degreesASecond * SENSOR_EVERY.inWholeMilliseconds / 1000
        repeat((abs(degrees) / abs(step)).toInt()) {
            if (steps.lastOrNull()?.second in listOf(WalkStep.RingDone, WalkStep.AllDone)) return
            bearing += step
            look(degreesASecond)
        }
    }

    fun stand(length: Duration) {
        val until = now + length
        while (now < until) look()
    }

    fun tiltTo(degrees: Double) {
        pitch = degrees
    }
}

fun walkWith(ring: WalkRing, slots: Iterable<Int>, walk: CarWalk = CarWalk()): CarWalk = slots.fold(walk) { kept, slot -> kept.with(ring, slot) }

fun roundOn(vararg rings: WalkRing): CarWalk = rings.fold(CarWalk()) { walk, ring -> walkWith(ring, 0 until SLOTS, walk) }
