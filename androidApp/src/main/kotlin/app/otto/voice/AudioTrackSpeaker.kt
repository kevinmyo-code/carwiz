package app.otto.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import java.util.concurrent.Executor
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class AudioTrackSpeaker(
    private val sounds: ClipSounds,
    private val log: VoiceLog,
    private val now: () -> Long = SystemClock::elapsedRealtime,
    private val writer: Executor = oneWriterThread(),
    private val openTrack: () -> AudioTrack = ::voiceTrack,
) : Speaker {
    private val generation = AtomicInteger()
    private var track: AudioTrack? = null

    @Volatile
    private var playingUntilMs = 0L

    @Volatile
    private var failure: Exception? = null

    override val playing: Boolean
        get() {
            throwIfFailed()
            return now() < playingUntilMs
        }

    override val untilQuiet: Duration
        get() {
            throwIfFailed()
            return maxOf(0L, playingUntilMs - now()).milliseconds
        }

    override fun play(clip: Clip) = queue(sounds.pcm(clip))

    override fun play(audio: ReplyAudio) = queue(audio.pcm)

    override fun stop() {
        generation.incrementAndGet()
        playingUntilMs = now()
        writer.execute { guarded(::close) }
    }

    private fun queue(pcm: ShortArray) {
        throwIfFailed()
        val from = maxOf(now(), playingUntilMs)
        playingUntilMs = from + pcm.size * MS_PER_SECOND / ReplyAudio.SAMPLE_RATE_HZ
        val queuedIn = generation.get()
        writer.execute { guarded { write(pcm, queuedIn) } }
    }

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
        val out = track ?: open()
        var at = 0
        while (at < pcm.size && queuedIn == generation.get()) {
            val wrote = out.write(pcm, at, minOf(CHUNK_SAMPLES, pcm.size - at))
            check(wrote >= 0) { "the speaker write failed with $wrote" }
            at += wrote
        }
    }

    private fun open(): AudioTrack = openTrack().also {
        track = it
        it.play()
        log.write("speaker on rate=${ReplyAudio.SAMPLE_RATE_HZ}")
    }

    private fun close() {
        val out = track ?: return
        track = null
        out.pause()
        out.flush()
        out.release()
        log.write("speaker off")
    }
}

private const val CHUNK_SAMPLES = ReplyAudio.SAMPLE_RATE_HZ / 50
private const val MS_PER_SECOND = 1_000L
private const val BYTES_PER_SAMPLE = 2
private const val IDLE_SECONDS = 5L
private const val BUFFERED_CHUNKS = 2

private fun oneWriterThread(): Executor = ThreadPoolExecutor(1, 1, IDLE_SECONDS, TimeUnit.SECONDS, LinkedBlockingQueue()).apply {
    allowCoreThreadTimeOut(true)
}

private fun voiceTrack(): AudioTrack {
    val format = AudioFormat.Builder()
        .setSampleRate(ReplyAudio.SAMPLE_RATE_HZ)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .build()
    val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    val minBytes = AudioTrack.getMinBufferSize(ReplyAudio.SAMPLE_RATE_HZ, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
    return AudioTrack.Builder()
        .setAudioAttributes(attributes)
        .setAudioFormat(format)
        .setTransferMode(AudioTrack.MODE_STREAM)
        .setBufferSizeInBytes(maxOf(minBytes, CHUNK_SAMPLES * BYTES_PER_SAMPLE * BUFFERED_CHUNKS))
        .build()
}
