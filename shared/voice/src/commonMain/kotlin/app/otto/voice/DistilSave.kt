package app.otto.voice

sealed interface DistilSave {
    data class Kept(val gated: MemoryGate.Gated) : DistilSave

    data object NoLongerPending : DistilSave

    data object CarGone : DistilSave

    data object NotSaved : DistilSave
}
