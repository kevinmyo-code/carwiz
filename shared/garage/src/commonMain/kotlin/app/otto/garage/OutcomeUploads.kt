package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.RepairKind
import app.otto.obd.DtcCode

enum class FixResult { Confirmed, Failed }

data class DiagnosisOutcome(
    val id: String,
    val car: CarDetails,
    val codes: Set<DtcCode>,
    val ranked: List<RepairKind>,
    val fixed: RepairKind,
    val result: FixResult,
    val daysToResult: Long,
)

sealed interface OutcomeSent {
    data object Stored : OutcomeSent

    data class Refused(val why: String) : OutcomeSent

    data class Failed(val why: String) : OutcomeSent
}

fun interface OutcomeUploads {
    suspend fun upload(outcome: DiagnosisOutcome): OutcomeSent
}
