package app.otto.voice

import app.otto.model.RepairWork
import app.otto.voice.TranscriptLine.Who

object RepairQuestion {
    fun about(done: RepairDone): String {
        val problem = done.symptom?.pointedAt ?: "it"
        return when (done.kind.work) {
            RepairWork.NewPart -> "So, did the ${done.kind.said} fix $problem?"
            RepairWork.FaultFixed -> "So, did fixing the ${done.kind.said} take care of $problem?"
            RepairWork.Unnamed -> "So, did that repair fix $problem?"
        }
    }

    fun askedIn(call: PastCall, done: RepairDone): Boolean =
        call.lines.any { it is PastLine.Said && it.who == Who.Otto && about(done) in it.text }
}
