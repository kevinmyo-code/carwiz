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
) : UnsentUploads {
    override suspend fun <T> held(work: suspend () -> T): T = transcripts.held { ratings.held { outcomes.held { logs.droppingUnsent(work) } } }

    override suspend fun withhold() {
        history.withholdDue()
        outcomes.withholdUnsent()
    }
}
