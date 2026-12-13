package app.otto.voice

import kotlin.time.Instant

interface UnreadableCallsCopy {
    suspend fun keep(text: String)

    suspend fun keptAt(): Instant?

    suspend fun drop()
}
