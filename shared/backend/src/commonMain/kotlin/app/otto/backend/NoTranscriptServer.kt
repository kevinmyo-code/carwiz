package app.otto.backend

import app.otto.voice.CallRating
import app.otto.voice.PastCall
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptUploads
import kotlin.time.Instant

object NoTranscriptServer : TranscriptUploads {
    private val refused = ServerAnswer.Refused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")

    override suspend fun upload(call: PastCall): ServerAnswer = refused

    override suspend fun rate(started: Instant, rating: CallRating.Told): ServerAnswer = refused

    override suspend fun delete(started: Instant): ServerAnswer = ServerAnswer.Done

    override suspend fun deleteAll(): ServerAnswer = ServerAnswer.Done
}
