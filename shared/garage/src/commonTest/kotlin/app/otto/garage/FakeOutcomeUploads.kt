package app.otto.garage

import kotlinx.coroutines.CompletableDeferred

class FakeOutcomeUploads : OutcomeUploads {
    val tried = mutableListOf<String>()
    val received = mutableListOf<DiagnosisOutcome>()
    val sent: List<DiagnosisOutcome> get() = received.map { it.copy(evidence = null) }
    var failing = false
    var refusing = false
    var answering: CompletableDeferred<Unit>? = null

    override suspend fun upload(outcome: DiagnosisOutcome): OutcomeSent {
        tried += outcome.id
        answering?.await()
        return when {
            failing -> OutcomeSent.Failed("network")
            refusing -> OutcomeSent.Refused("http_400")
            else -> OutcomeSent.Stored.also { received += outcome }
        }
    }
}
