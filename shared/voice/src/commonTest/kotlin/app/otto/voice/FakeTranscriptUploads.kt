package app.otto.voice

import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred

class FakeTranscriptUploads : TranscriptUploads {
    val stored = mutableMapOf<Instant, PastCall>()
    val attempts = mutableListOf<Instant>()
    val answers = ArrayDeque<ServerAnswer>()
    var deletes: ServerAnswer = ServerAnswer.Done
    var deleteCalls = 0
        private set
    var gate: CompletableDeferred<Unit>? = null
    var storeBeforeAnswer = true

    override suspend fun upload(call: PastCall): ServerAnswer {
        attempts += call.started
        gate?.await()
        val answer = answers.removeFirstOrNull() ?: ServerAnswer.Done
        if (answer == ServerAnswer.Done || (answer is ServerAnswer.Failed && storeBeforeAnswer)) {
            if (call.started !in stored) stored[call.started] = call
        }
        return answer
    }

    override suspend fun delete(started: Instant): ServerAnswer {
        deleteCalls++
        if (deletes == ServerAnswer.Done) stored.remove(started)
        return deletes
    }

    override suspend fun deleteAll(): ServerAnswer {
        deleteCalls++
        if (deletes == ServerAnswer.Done) stored.clear()
        return deletes
    }
}
