package app.otto.voice

import app.otto.model.RepairWork
import app.otto.voice.TranscriptLine.Who

object RepairQuestion {
    fun about(done: RepairDone): String {
        val problem = done.symptom?.pointedAt ?: "it"
        return when (done.kind.work) {
            RepairWork.NewPart -> "Did the ${done.kind.said} fix $problem?"
            RepairWork.FaultFixed -> "Did fixing the ${done.kind.said} take care of $problem?"
            RepairWork.Unnamed -> "Did that repair fix $problem?"
        }
    }

    fun askedIn(call: PastCall, done: RepairDone): Boolean =
        call.lines.any { it is PastLine.Said && it.who == Who.Otto && it.text.contains(about(done), ignoreCase = true) }
}
