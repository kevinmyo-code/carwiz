package app.otto.graph

import app.otto.garage.LogUploader
import app.otto.garage.OutcomeUploader
import app.otto.voice.CallHistory
import app.otto.voice.RatingUploader
import app.otto.voice.TranscriptUploader

internal class GraphUploads(
    private val history: CallHistory,
    private val transcripts: TranscriptUploader,
    private val ratings: RatingUploader,
    private val outcomes: OutcomeUploader,
    private val logs: LogUploader,
    private val reports: ReportOutbox,
    private val sync: PhoneSync?,
) : UnsentUploads {
    override suspend fun <T> held(work: suspend () -> T): T = syncHeld { transcripts.held { ratings.held { outcomes.held { reports.held { logs.droppingUnsent(work) } } } } }

    override suspend fun withhold() {
        history.withholdDue()
        outcomes.withholdUnsent()
    }

    private suspend fun <T> syncHeld(work: suspend () -> T): T = if (sync == null) work() else sync.held(work)
}
