package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async

class ClipsAhead(private val decodes: CoroutineScope, private val log: VoiceLog, private val load: () -> CallClips) {
    private var decoding: Deferred<CallClips>? = null

    fun decodeAhead() {
        if (decoding == null) decoding = decode()
    }

    suspend fun ready(): CallClips = try {
        (decoding ?: decode().also { decoding = it }).await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalStateException) {
        decode().also { decoding = it }.await()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun decoded(): CallClips = checkNotNull(decoding) { "a call asked for the fixed clips before anything decoded them" }.getCompleted()

    private fun decode(): Deferred<CallClips> = decodes.async {
        try {
            load()
        } catch (e: IllegalStateException) {
            log.write("FIXED CLIPS UNREADABLE: ${e.message}; the next call tries again")
            throw e
        }
    }
}
