package app.otto.voice

import kotlin.time.Instant

class FakeUnreadableCallsCopy(private val now: Instant = today, var text: String? = null, var keptAt: Instant? = null, var fails: Boolean = false) : UnreadableCallsCopy {
    override suspend fun keep(text: String) {
        if (fails) throw IllegalStateException("disk full")
        this.text = text
        keptAt = now
    }

    override suspend fun keptAt(): Instant? = keptAt

    override suspend fun drop() {
        if (fails) throw IllegalStateException("disk failed")
        text = null
        keptAt = null
    }
}
