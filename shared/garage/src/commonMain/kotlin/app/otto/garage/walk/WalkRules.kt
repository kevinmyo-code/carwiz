package app.otto.garage.walk

private const val SLOTS_LOOKED_AHEAD = 2

internal class WalkScene(guide: WalkGuide, moment: WalkMoment) {
    private val walk = guide.walk
    private val ring = guide.ring
    private val taken = walk.slots(ring)
    private val way = guide.trail.way
    val slot = slotAt(guide.bearing(moment.heading))
    val slotIsEmpty = slot !in taken
    private val waysToWalk = way?.let(::listOf) ?: WalkWay.entries
    val hasPhotosNear = slotIsEmpty || waysToWalk.all { way -> (1..SLOTS_LOOKED_AHEAD).any { slotToward(way, it) !in taken } }
    val ringIsRound = walk.isRound(ring)
    val allAreRound = walk.nextRing == null
    val looksTooHigh = moment.pitch > ring.pitch.endInclusive
    val looksTooLow = moment.pitch < ring.pitch.start
    val turnsTooFast = guide.fastSince != null
    val keepsTurningTooFast = guide.fastSince?.let { moment.at - it >= WalkGuide.FAST_FOR } ?: false
    val cameraIsReady = !moment.cameraBusy && (guide.lastTake?.let { moment.at - it >= WalkGuide.BETWEEN_PHOTOS } ?: true)

    fun toNearestGap(): WalkHint.WalkToGap {
        val ways = walk.wideGaps(ring).flatMap { gap ->
            listOf(
                (gap.first - slot).mod(SLOTS) to WalkHint.WalkToGap(sideAt((gap.first + 1).mod(SLOTS)), WalkWay.Left),
                (slot - gap.last).mod(SLOTS) to WalkHint.WalkToGap(sideAt((gap.last - 1).mod(SLOTS)), WalkWay.Right),
            )
        }
        return ways.minBy { (slotsAway, _) -> slotsAway }.second
    }

    private fun slotToward(way: WalkWay, steps: Int): Int = (slot + way.step * steps).mod(SLOTS)
}

internal class WalkRule(val applies: WalkScene.() -> Boolean, val step: WalkScene.() -> WalkStep)

internal val walkRules: List<WalkRule> = listOf(
    WalkRule({ !hasPhotosNear && allAreRound }, { WalkStep.AllDone }),
    WalkRule({ !hasPhotosNear && ringIsRound }, { WalkStep.RingDone }),
    WalkRule({ hasPhotosNear && looksTooHigh }, { WalkHint.TiltDown }),
    WalkRule({ hasPhotosNear && looksTooLow }, { WalkHint.TiltUp }),
    WalkRule({ hasPhotosNear && keepsTurningTooFast }, { WalkHint.SlowDown }),
    WalkRule({ slotIsEmpty && !turnsTooFast && cameraIsReady }, { WalkStep.Take(slot) }),
    WalkRule({ hasPhotosNear }, { WalkHint.KeepWalking }),
    WalkRule({ true }, { toNearestGap() }),
)
