package app.otto.backend

import app.otto.garage.DiagnosisOutcome
import app.otto.garage.OutcomeSent
import app.otto.garage.OutcomeUploads

object NoOutcomeServer : OutcomeUploads {
    override suspend fun upload(outcome: DiagnosisOutcome): OutcomeSent = OutcomeSent.Refused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")
}
