package app.otto.voice

import app.otto.model.UserName

fun interface CallDistiller {
    suspend fun distill(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>, cases: List<RepairCase>): Distilled
}

sealed interface Distilled {
    data class Changes(
        val note: String,
        val changes: List<MemoryChange>,
        val name: UserName? = null,
        val profile: List<ProfileAnswer> = emptyList(),
        val diagnosis: CallDiagnosis? = null,
        val repairs: List<RepairAnswer> = emptyList(),
    ) : Distilled

    data class Retry(val reason: String) : Distilled

    data class Skipped(val reason: String) : Distilled

    data class Failed(val reason: String) : Distilled
}

sealed interface MemoryChange {
    data class Learn(val kind: MemoryKind, val text: String, val ask: String? = null) : MemoryChange

    data class Replace(val id: MemoryId, val text: String, val ask: String? = null) : MemoryChange

    data class Mentioned(val id: MemoryId) : MemoryChange

    data class Resolve(val id: MemoryId) : MemoryChange
}
