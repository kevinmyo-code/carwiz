package app.otto.graph

import app.otto.garage.DiagnosisOutcome
import app.otto.garage.GuessOrigin
import app.otto.garage.OutcomeSent
import app.otto.garage.OutcomeUploads
import app.otto.voice.CallHistory

class CasesNameSharedCalls(private val outcomes: OutcomeUploads, private val calls: CallHistory) : OutcomeUploads {
    override suspend fun upload(outcome: DiagnosisOutcome): OutcomeSent = outcomes.upload(outcome.copy(origin = outcome.origin?.shared()))

    private suspend fun GuessOrigin.shared(): GuessOrigin = copy(call = call?.takeIf { calls.mayBeOnServer(it) })
}
