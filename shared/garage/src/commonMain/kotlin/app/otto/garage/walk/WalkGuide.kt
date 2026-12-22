package app.otto.garage.walk

import app.otto.garage.CarSide
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class WalkMoment(val heading: Double, val pitch: Double, val turnRate: Double, val at: Duration, val cameraBusy: Boolean)

sealed interface WalkStep {
    data class Take(val slot: Int) : WalkStep

    data object RingDone : WalkStep

    data object AllDone : WalkStep
}

sealed interface WalkHint : WalkStep {
    data object SlowDown : WalkHint

    data object TiltDown : WalkHint

    data object TiltUp : WalkHint

    data object KeepWalking : WalkHint

    data class WalkToGap(val side: CarSide, val way: WalkWay) : WalkHint
}

class WalkTurn(val guide: WalkGuide, val step: WalkStep)

internal data class ShownHint(val hint: WalkHint, val since: Duration)

internal data class Trail(val way: WalkWay?, val edge: Double) {
    fun to(bearing: Double): Trail {
        val moved = turnBetween(edge, bearing)
        val heading = if (moved > 0) WalkWay.Left else WalkWay.Right
        return if (heading == way || abs(moved) >= TURNED_BACK_DEGREES) Trail(heading, bearing) else this
    }

    private companion object {
        const val TURNED_BACK_DEGREES = 15.0
    }
}

@ConsistentCopyVisibility
data class WalkGuide private constructor(
    val walk: CarWalk,
    val ring: WalkRing,
    private val start: Double,
    internal val trail: Trail,
    internal val lastTake: Duration?,
    internal val fastSince: Duration?,
    private val shown: ShownHint?,
) {
    constructor(walk: CarWalk, ring: WalkRing, startHeading: Double) : this(walk, ring, startHeading, Trail(way = null, edge = 0.0), null, null, null)

    fun bearing(heading: Double): Double = bearingFrom(start, heading)

    fun onRing(next: WalkRing): WalkGuide = WalkGuide(walk, next, start)

    fun kept(ring: WalkRing, slot: Int): WalkGuide = copy(walk = walk.with(ring, slot))

    fun look(moment: WalkMoment): WalkTurn {
        val seen = copy(
            trail = trail.to(bearing(moment.heading)),
            fastSince = if (moment.turnRate > SHARP_TURN_RATE) fastSince ?: moment.at else null,
        )
        val scene = WalkScene(seen, moment)
        return when (val step = walkRules.first { it.applies(scene) }.step(scene)) {
            is WalkStep.Take -> WalkTurn(seen.copy(lastTake = moment.at), step)
            is WalkHint -> seen.showing(step, moment.at)
            WalkStep.RingDone, WalkStep.AllDone -> WalkTurn(seen, step)
        }
    }

    private fun showing(wanted: WalkHint, at: Duration): WalkTurn {
        val now = shown?.takeIf { it.hint == wanted || at - it.since < HINT_HELD_FOR } ?: ShownHint(wanted, at)
        return WalkTurn(copy(shown = now), now.hint)
    }

    companion object {
        const val SHARP_TURN_RATE = 20.0
        val BETWEEN_PHOTOS = 250.milliseconds
        val HINT_HELD_FOR = 800.milliseconds
        val FAST_FOR = 400.milliseconds
    }
}
