package app.otto.graph

import app.otto.garage.LogDelete
import app.otto.garage.LogUploader
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptUploads

class LogsGoWithTranscripts(private val transcripts: TranscriptUploads, private val logs: LogUploader) : TranscriptUploads by transcripts {
    override suspend fun deleteAll(): ServerAnswer {
        val answer = transcripts.deleteAll()
        if (answer != ServerAnswer.Done) return answer
        return when (val deleted = logs.deleteAll()) {
            LogDelete.Done -> ServerAnswer.Done
            is LogDelete.Failed -> ServerAnswer.Failed("diagnostic logs: ${deleted.why}")
        }
    }
}
