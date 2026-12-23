package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import kotlin.time.Instant

enum class FixResult { Confirmed, Failed }

sealed interface OutcomeStage {
    data object Open : OutcomeStage

    data class Fixed(val kind: RepairKind, val driverSaysItWorked: Boolean) : OutcomeStage

    data class Judged(val kind: RepairKind, val result: FixResult, val proof: FixProof, val daysToResult: Long) : OutcomeStage
}

data class DiagnosisOutcome(
    val id: String,
    val car: CarDetails,
    val codes: Set<DtcCode>,
    val symptom: Symptom?,
    val ranked: List<RepairKind>,
    val stage: OutcomeStage,
    val grade: FixGrade?,
    val evidence: OutcomeEvidence? = null,
    val origin: GuessOrigin? = null,
)

data class GuessOrigin(val appVersion: String, val call: Instant?)

data class OutcomeEvidence(
    val miles: Miles?,
    val cost: Money?,
    val codesBack: Set<DtcCode>,
    val before: CaseSnapshot,
    val after: CaseSnapshot?,
) {
    companion object {
        private const val MILES_STEP = 5_000

        internal fun of(diagnosis: Diagnosis): OutcomeEvidence? = diagnosis.evidence?.let { evidence ->
            val logged = (diagnosis.state as? DiagnosisState.Linked)?.fix?.source as? FixSource.Logged
            OutcomeEvidence(
                miles = diagnosis.miles?.let { Miles((it.value + MILES_STEP / 2) / MILES_STEP * MILES_STEP) },
                cost = logged?.entry?.details?.cost,
                codesBack = (diagnosis.state as? DiagnosisState.Failed)?.codesBack.orEmpty(),
                before = evidence.before,
                after = evidence.after,
            )
        }
    }
}

sealed interface OutcomeSent {
    data object Stored : OutcomeSent

    data class Refused(val why: String) : OutcomeSent

    data class Failed(val why: String) : OutcomeSent
}

fun interface OutcomeUploads {
    suspend fun upload(outcome: DiagnosisOutcome): OutcomeSent
}
