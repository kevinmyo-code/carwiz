package app.otto.backend

import app.otto.voice.PastCall
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptUploads
import kotlin.time.Instant

object NoTranscriptServer : TranscriptUploads {
    override suspend fun upload(call: PastCall): ServerAnswer = ServerAnswer.Refused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")

    override suspend fun delete(started: Instant): ServerAnswer = ServerAnswer.Done

    override suspend fun deleteAll(): ServerAnswer = ServerAnswer.Done
}
