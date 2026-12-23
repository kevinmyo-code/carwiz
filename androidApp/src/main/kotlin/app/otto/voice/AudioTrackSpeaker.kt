package app.otto.voice

import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.SystemClock
import java.util.concurrent.Executor
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class AudioTrackSpeaker(
    private val sounds: ClipSounds,
    private val log: VoiceLog,
    private val now: () -> Long = SystemClock::elapsedRealtime,
    private val writer: Executor = oneWriterThread(),
    private val openTrack: () -> AudioTrack = ::voiceTrack,
) : Speaker {
    private class OpenTrack(val track: AudioTrack, val generation: Int)

    private val generation = AtomicInteger()
    private val trackLock = Any()
    private var track: OpenTrack? = null
    private var volume = AudioTrack.getMaxVolume()
    private val firstEndLogged = AtomicBoolean()
    private val queues = AtomicLong()
    private val lateEndLoggedFor = AtomicLong(-1)

    @Volatile
    private var playingUntilMs = 0L

    @Volatile
    private var queuedFrames = 0L

    @Volatile
    private var failure: Exception? = null

    override val playing: Boolean
        get() {
            throwIfFailed()
            val queued = queuedFrames
            val endedBy = endedBy(queued) ?: return true
            if (queued > 0 && worthLogging(endedBy)) log.write("playback_end source=${endedBy.wire}")
            return false
        }

    override val untilQuiet: Duration
        get() {
            throwIfFailed()
            return maxOf(0L, playingUntilMs - now()).milliseconds
        }

    override fun play(clip: Clip) = queue(sounds.pcm(clip))

    override fun play(audio: ReplyAudio) = queue(audio.pcm)

    override fun volume(share: Float) {
        synchronized(trackLock) {
            volume = share
            playingTrack()?.setVolume(share)
        }
    }

    override fun stop() {
        val stoppedAt = generation.incrementAndGet()
        queuedFrames = 0
        playingUntilMs = now()
        writer.execute { guarded { closeBefore(stoppedAt) } }
    }

    private fun queue(pcm: ShortArray) {
        throwIfFailed()
        val from = maxOf(now(), playingUntilMs)
        playingUntilMs = from + Playback.lasts(pcm.size).inWholeMilliseconds
        queuedFrames += pcm.size
        queues.incrementAndGet()
        val queuedIn = generation.get()
        writer.execute { guarded { write(pcm, queuedIn) } }
    }

    private fun endedBy(queued: Long): PlaybackEndSource? {
        val played = presented() ?: return PlaybackEndSource.Estimate.takeIf { now() >= playingUntilMs }
        played.source.end.takeIf { played.frames >= queued && now() >= playingUntilMs }?.let { return it }
        return PlaybackEndSource.LateLimit.takeIf { now() >= playingUntilMs + LATE_LIMIT_MS }
    }

    private fun worthLogging(endedBy: PlaybackEndSource): Boolean {
        val first = firstEndLogged.compareAndSet(false, true)
        val lastQueued = queues.get()
        val newLateEnd = endedBy == PlaybackEndSource.LateLimit && lateEndLoggedFor.getAndSet(lastQueued) != lastQueued
        return first || newLateEnd
    }

    private fun presented(): PlayedFrames? = synchronized(trackLock) {
        playingTrack()?.playedFrames()
    }

    private fun playingTrack(): AudioTrack? = track?.takeIf { it.generation == generation.get() }?.track

    private fun guarded(task: () -> Unit) {
        try {
            task()
        } catch (e: Exception) {
            failure = e
            log.write("speaker failed: $e")
        }
    }

    private fun throwIfFailed() {
        failure?.let { throw IllegalStateException("the speaker failed", it) }
    }

    private fun write(pcm: ShortArray, queuedIn: Int) {
        if (queuedIn != generation.get()) return
        val out = track?.takeIf { it.generation == queuedIn }?.track ?: run {
            closeBefore(queuedIn)
            open(queuedIn)
        }
        var at = 0
        while (at < pcm.size && queuedIn == generation.get()) {
            val wrote = out.write(pcm, at, minOf(CHUNK_SAMPLES, pcm.size - at))
            check(wrote >= 0) { "the speaker write failed with $wrote" }
            at += wrote
        }
    }

    private fun open(queuedIn: Int): AudioTrack = openTrack().also {
        it.playbackParams = PlaybackParams().setSpeed(Playback.SPEED).setPitch(KEPT_PITCH)
        synchronized(trackLock) {
            it.setVolume(volume)
            track = OpenTrack(it, queuedIn)
        }
        it.play()
        log.write("speaker on rate=${ReplyAudio.SAMPLE_RATE_HZ} speed=${Playback.SPEED}")
    }

    private fun closeBefore(stoppedAt: Int) {
        val out = synchronized(trackLock) { track?.takeIf { it.generation < stoppedAt }?.also { track = null } }?.track ?: return
        out.pause()
        out.flush()
        out.release()
        log.write("speaker off")
    }
}

private const val CHUNK_SAMPLES = ReplyAudio.SAMPLE_RATE_HZ / 50
private const val KEPT_PITCH = 1f
private const val LATE_LIMIT_MS = 1_000L
private const val BYTES_PER_SAMPLE = 2
private const val IDLE_SECONDS = 5L
private const val BUFFERED_CHUNKS = 2
private val SPEED_HEADROOM = ceil(Playback.SPEED).toInt()

private fun oneWriterThread(): Executor = ThreadPoolExecutor(1, 1, IDLE_SECONDS, TimeUnit.SECONDS, LinkedBlockingQueue()).apply {
    allowCoreThreadTimeOut(true)
}

private fun voiceTrack(): AudioTrack {
    val format = AudioFormat.Builder()
        .setSampleRate(ReplyAudio.SAMPLE_RATE_HZ)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .build()
    val minBytes = AudioTrack.getMinBufferSize(ReplyAudio.SAMPLE_RATE_HZ, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
    return AudioTrack.Builder()
        .setAudioAttributes(callAudioAttributes)
        .setAudioFormat(format)
        .setTransferMode(AudioTrack.MODE_STREAM)
        .setBufferSizeInBytes(maxOf(minBytes * SPEED_HEADROOM, CHUNK_SAMPLES * BYTES_PER_SAMPLE * BUFFERED_CHUNKS))
        .build()
}
