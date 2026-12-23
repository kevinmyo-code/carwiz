package app.otto.voice

import kotlinx.coroutines.Job

internal data class OverOtto(val reason: CutReason, val nod: NodMeaning)

internal sealed interface UserTurn {
    val overOtto: OverOtto? get() = null
    val paused: Boolean get() = false

    data object Quiet : UserTurn

    data class Talking(override val paused: Boolean, override val overOtto: OverOtto?) : UserTurn

    data class Settling(override val overOtto: OverOtto?, val job: Job) : UserTurn {
        override val paused get() = true
    }
}
