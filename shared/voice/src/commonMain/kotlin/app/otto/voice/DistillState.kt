package app.otto.voice

sealed interface DistillState {
    data class Pending(val attempts: Int) : DistillState

    data object Done : DistillState

    data class Skipped(val reason: String) : DistillState

    data class GaveUp(val reason: String) : DistillState

    val unread: Boolean get() = this is Pending || this is GaveUp
}
