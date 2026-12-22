package app.otto.voice

import kotlin.time.Instant

sealed interface ServerAnswer {
    data object Done : ServerAnswer

    data class Refused(val why: String) : ServerAnswer

    data class Failed(val why: String) : ServerAnswer
}

interface TranscriptUploads {
    suspend fun upload(call: PastCall): ServerAnswer

    suspend fun rate(started: Instant, rating: CallRating.Told): ServerAnswer

    suspend fun delete(started: Instant): ServerAnswer

    suspend fun deleteAll(): ServerAnswer
}
