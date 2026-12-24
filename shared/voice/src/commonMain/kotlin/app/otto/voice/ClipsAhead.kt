package app.otto.voice

import app.otto.voice.demo.PlaceholderClips
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ClipsAhead(
    private val decodes: CoroutineScope,
    private val log: VoiceLog,
    private val voice: StateFlow<OttoVoice>,
    random: Random,
    private val load: (OttoVoice) -> FixedClips,
) {
    private val lock = SynchronizedObject()
    private val decoding = mutableMapOf<OttoVoice, Deferred<FixedClips>>()
    private var playing: FixedClips? = null
    private val clips = CallClips(ClipPicker({ current().variants(it) }, random)) { clip -> soundsOf(clip).pcm(clip) }

    fun decodeAhead() {
        decodes.launch(start = CoroutineStart.UNDISPATCHED) { voice.collect(::decodingOf) }
    }

    suspend fun ready(): CallClips {
        val chosen = voice.value
        val decoded = try {
            decodingOf(chosen).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            decodingOf(chosen).await()
        }
        synchronized(lock) { playing = decoded }
        return clips
    }

    fun decoded(): CallClips {
        current()
        return clips
    }

    private fun current(): FixedClips = synchronized(lock) {
        checkNotNull(finished(voice.value) ?: playing) { "a call asked for the fixed clips before anything decoded them" }.also { playing = it }
    }

    private fun soundsOf(clip: Clip): ClipSounds = synchronized(lock) { decoding.keys.mapNotNull(::finished).firstOrNull { clip in it } } ?: PlaceholderClips

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun finished(voice: OttoVoice): FixedClips? = decoding[voice]?.takeIf { it.isCompleted && !it.isCancelled }?.getCompleted()

    private fun decodingOf(voice: OttoVoice): Deferred<FixedClips> = synchronized(lock) {
        decoding[voice]?.takeUnless { it.isCancelled } ?: decode(voice).also { decoding[voice] = it }
    }

    private fun decode(voice: OttoVoice): Deferred<FixedClips> {
        val loading = decodes.async { loggingUnreadable { load(voice) } }
        decodes.launch { decodeRest(loading) }
        return loading
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun decodeRest(loading: Deferred<FixedClips>) {
        loading.join()
        if (loading.isCancelled) return
        try {
            loggingUnreadable { loading.getCompleted().decodeAll() }
        } catch (_: IllegalStateException) {
            return
        }
    }

    private fun <T> loggingUnreadable(read: () -> T): T = try {
        read()
    } catch (e: IllegalStateException) {
        log.write("FIXED CLIPS UNREADABLE: ${e.message}; the next call tries again")
        throw e
    }
}
