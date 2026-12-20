package app.otto.voice

import kotlinx.coroutines.Job

internal sealed interface UserTurn {
    val overOtto: CutReason? get() = null

    data object Quiet : UserTurn

    data class Talking(val paused: Boolean, override val overOtto: CutReason?) : UserTurn

    data class Settling(override val overOtto: CutReason?, val job: Job) : UserTurn
}
