package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.garage.walk.CarWalk
import app.otto.garage.walk.WalkFrame
import app.otto.garage.walk.WalkGuide
import app.otto.garage.walk.WalkHint
import app.otto.garage.walk.WalkMoment
import app.otto.garage.walk.WalkRing
import app.otto.garage.walk.WalkShot
import app.otto.garage.walk.WalkStep
import app.otto.model.CarId
import app.otto.storage.CarWalkFolder
import app.otto.walk.PhoneAim
import java.io.File
import java.io.IOException
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WalkPhase {
    data object Loading : WalkPhase

    data object Unreadable : WalkPhase

    data class Resting(val trouble: WalkTrouble?) : WalkPhase

    sealed interface CameraOn : WalkPhase {
        val ring: WalkRing
    }

    data class InFront(override val ring: WalkRing) : CameraOn

    data class Walking(override val ring: WalkRing, val hint: WalkHint) : CameraOn

    data class LapDone(val done: WalkRing, override val ring: WalkRing) : CameraOn
}

class CarWalkViewModel(private val folder: CarWalkFolder, private val clock: Clock = Clock.System) : ViewModel() {
    private class Guided(val car: CarId, var guide: WalkGuide)

    private val phases = MutableStateFlow<WalkPhase>(WalkPhase.Loading)
    val phase: StateFlow<WalkPhase> = phases.asStateFlow()
    private val walks = MutableStateFlow(CarWalk())
    val walk: StateFlow<CarWalk> = walks.asStateFlow()
    private val places = MutableStateFlow<Double?>(null)
    val bearing: StateFlow<Double?> = places.asStateFlow()

    private var car: CarId? = null
    private var guided: Guided? = null
    private var heading: Double? = null
    private var saving = false
    private var failures = 0

    fun open(opened: CarId) {
        car = opened
        phases.value = WalkPhase.Loading
        viewModelScope.launch {
            try {
                walks.value = folder.read(opened)?.walk ?: CarWalk()
                rest(null)
            } catch (_: IOException) {
                walks.value = CarWalk()
                phases.value = WalkPhase.Unreadable
            }
        }
    }

    fun start() {
        val ring = walks.value.nextRing ?: return
        viewModelScope.launch {
            failures = 0
            heading = null
            if (folder.hasRoomFor(CarWalkFolder.WALK_AND_ZIP_BYTES)) phases.value = WalkPhase.InFront(ring) else rest(WalkTrouble.NoRoom)
        }
    }

    fun standsInFront() {
        val phase = phases.value as? WalkPhase.InFront ?: return
        val from = heading ?: return
        guided = Guided(car ?: return, WalkGuide(walks.value, phase.ring, from))
        phases.value = WalkPhase.Walking(phase.ring, WalkHint.KeepWalking)
    }

    fun startLap() {
        val phase = phases.value as? WalkPhase.LapDone ?: return
        guided?.let { it.guide = it.guide.onRing(phase.ring) }
        phases.value = WalkPhase.Walking(phase.ring, WalkHint.KeepWalking)
    }

    fun aimed(aim: PhoneAim, take: suspend (File) -> WalkFrame) {
        heading = aim.heading
        val now = guided ?: return
        places.value = now.guide.bearing(aim.heading)
        if (phases.value !is WalkPhase.Walking) return
        val turn = now.guide.look(WalkMoment(aim.heading, aim.pitch, aim.turnRate, aim.at, saving))
        now.guide = turn.guide
        when (val step = turn.step) {
            is WalkStep.Take -> keep(now, WalkShot(now.guide.ring, step.slot, now.guide.bearing(aim.heading), aim.pitch, clock.now()), take)
            is WalkHint -> phases.value = WalkPhase.Walking(now.guide.ring, step)
            WalkStep.RingDone -> phases.value = WalkPhase.LapDone(now.guide.ring, checkNotNull(now.guide.walk.nextRing) { "every lap is done" })
            WalkStep.AllDone -> stop()
        }
    }

    fun stop(trouble: WalkTrouble? = null) {
        if (phases.value is WalkPhase.CameraOn) rest(trouble)
    }

    fun rest(trouble: WalkTrouble?) {
        guided = null
        places.value = null
        phases.value = WalkPhase.Resting(trouble)
    }

    fun startOver() {
        val from = car ?: return
        viewModelScope.launch {
            try {
                folder.remove(from)
                walks.value = CarWalk()
                rest(null)
            } catch (_: IllegalStateException) {
                rest(WalkTrouble.NotDeleted)
            }
        }
    }

    suspend fun zip(name: String): File? = try {
        car?.let { folder.zip(it, name) }
    } catch (_: IOException) {
        rest(WalkTrouble.NotZipped)
        null
    }

    private fun keep(now: Guided, shot: WalkShot, take: suspend (File) -> WalkFrame) {
        saving = true
        viewModelScope.launch {
            try {
                val kept = folder.keep(now.car, shot, take).walk
                now.guide = now.guide.kept(shot.ring, shot.slot)
                if (car == now.car) walks.value = kept
                failures = 0
            } catch (_: IOException) {
                missed()
            } finally {
                saving = false
            }
        }
    }

    private suspend fun missed() {
        failures++
        if (failures < MOST_FAILURES) return
        stop(if (folder.hasRoomFor(CarWalkFolder.PHOTO_BYTES)) WalkTrouble.CameraFailed else WalkTrouble.NoRoom)
    }

    private companion object {
        const val MOST_FAILURES = 3
    }
}
