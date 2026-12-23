package app.otto.ios

import app.otto.garage.model3d.FEWEST_WALK_PHOTOS
import app.otto.garage.walk.CarWalk
import app.otto.garage.walk.PhoneAim
import app.otto.garage.walk.WalkFrame
import app.otto.garage.walk.WalkHint
import app.otto.garage.walk.WalkPhase
import app.otto.garage.walk.WalkRing
import app.otto.garage.walk.WalkTrouble
import app.otto.model.CarId
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import okio.IOException

interface WalkPhotographer {
    fun take(into: String, onTaken: (width: Int, height: Int, focalPx: Double?) -> Unit, onFailed: (why: String) -> Unit)
}

class PhoneCarWalk internal constructor(parts: Phone3dParts, private val scope: CoroutineScope) {
    private val walking = parts.walking

    fun watch(car: String, onChange: (CarWalkView) -> Unit): CallWatch {
        walking.open(CarId(car))
        return CallWatch(scope.launch { combine(walking.phase, walking.walk, walking.bearing, ::carWalkView).collect { onChange(it) } })
    }

    fun start() = walking.start()

    fun standsInFront() = walking.standsInFront()

    fun startLap() = walking.startLap()

    fun stop() = walking.stop()

    fun startOver() = walking.startOver()

    fun cameraFailed() = walking.stop(WalkTrouble.CameraFailed)

    fun cameraRefused() = walking.rest(WalkTrouble.CameraRefused)

    fun noSensors() = walking.rest(WalkTrouble.NoSensors)

    fun aimed(heading: Double, pitch: Double, turnRate: Double, atSeconds: Double, camera: WalkPhotographer) =
        walking.aimed(PhoneAim(heading, pitch, turnRate, atSeconds.seconds)) { into -> camera.photo(into.toString()) }

    private suspend fun WalkPhotographer.photo(into: String): WalkFrame = suspendCancellableCoroutine { done ->
        take(
            into,
            onTaken = { width, height, focalPx -> if (done.isActive) done.resume(WalkFrame(width, height, focalPx)) },
            onFailed = { why -> if (done.isActive) done.resumeWithException(IOException(why)) },
        )
    }
}

class CarWalkView internal constructor(
    val phase: WalkPhaseView,
    val photos: Int,
    val enoughPhotos: Boolean,
    val rings: List<WalkRingView>,
    val bearing: Double?,
)

class WalkRingView internal constructor(val ring: String, val taken: Set<Int>, val missing: List<String>)

sealed class WalkPhaseView

object WalkLoadingView : WalkPhaseView()

object WalkUnreadableView : WalkPhaseView()

class WalkRestingView internal constructor(val trouble: String?) : WalkPhaseView()

class WalkInFrontView internal constructor(val ring: String) : WalkPhaseView()

class WalkWalkingView internal constructor(val ring: String, val hint: WalkHintView) : WalkPhaseView()

class WalkLapDoneView internal constructor(val done: String, val next: String) : WalkPhaseView()

class WalkHintView internal constructor(val name: String, val toward: WalkGapView?)

class WalkGapView internal constructor(val side: String, val way: String)

private fun carWalkView(phase: WalkPhase, walk: CarWalk, bearing: Double?) = CarWalkView(
    phase = phaseView(phase),
    photos = walk.photos,
    enoughPhotos = walk.photos >= FEWEST_WALK_PHOTOS,
    rings = WalkRing.entries.map { ring -> WalkRingView(ring.name, walk.slots(ring), walk.missing(ring).map { it.name }) },
    bearing = bearing,
)

private fun phaseView(phase: WalkPhase): WalkPhaseView = when (phase) {
    WalkPhase.Loading -> WalkLoadingView
    WalkPhase.Unreadable -> WalkUnreadableView
    is WalkPhase.Resting -> WalkRestingView(phase.trouble?.name)
    is WalkPhase.InFront -> WalkInFrontView(phase.ring.name)
    is WalkPhase.Walking -> WalkWalkingView(phase.ring.name, hintView(phase.hint))
    is WalkPhase.LapDone -> WalkLapDoneView(phase.done.name, phase.ring.name)
}

private fun hintView(hint: WalkHint): WalkHintView = when (hint) {
    WalkHint.SlowDown -> WalkHintView("SlowDown", null)
    WalkHint.TiltDown -> WalkHintView("TiltDown", null)
    WalkHint.TiltUp -> WalkHintView("TiltUp", null)
    WalkHint.KeepWalking -> WalkHintView("KeepWalking", null)
    is WalkHint.WalkToGap -> WalkHintView("WalkToGap", WalkGapView(hint.side.name, hint.way.name))
}
