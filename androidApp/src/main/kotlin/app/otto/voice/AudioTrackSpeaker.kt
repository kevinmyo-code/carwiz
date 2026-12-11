package app.otto.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class AudioTrackSpeaker(
    private val sounds: ClipSounds,
    private val log: VoiceLog,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) : Speaker {
    private val writer = ThreadPoolExecutor(1, 1, IDLE_SECONDS, TimeUnit.SECONDS, LinkedBlockingQueue()).apply {
        allowCoreThreadTimeOut(true)
    }
    private val generation = AtomicInteger()
    private var track: AudioTrack? = null

    @Volatile
    private var playingUntilMs = 0L

    override val playing: Boolean get() = now() < playingUntilMs

    override fun play(clip: Clip) = queue(sounds.pcm(clip))

    override fun play(audio: ReplyAudio) = queue(audio.pcm)

    override fun stop() {
        generation.incrementAndGet()
        playingUntilMs = now()
        writer.execute { close() }
    }

    private fun queue(pcm: ShortArray) {
        val from = maxOf(now(), playingUntilMs)
        playingUntilMs = from + pcm.size * MS_PER_SECOND / ReplyAudio.SAMPLE_RATE_HZ
        val queuedIn = generation.get()
        writer.execute { write(pcm, queuedIn) }
    }

    private fun write(pcm: ShortArray, queuedIn: Int) {
        if (queuedIn != generation.get()) return
        val out = track ?: open().also { track = it }
        var at = 0
        while (at < pcm.size && queuedIn == generation.get()) {
            val wrote = out.write(pcm, at, minOf(CHUNK_SAMPLES, pcm.size - at))
            check(wrote >= 0) { "the speaker write failed with $wrote" }
            at += wrote
        }
    }

    private fun open(): AudioTrack {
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
            .setBufferSizeInBytes(maxOf(minBytes, CHUNK_SAMPLES * BYTES_PER_SAMPLE * 2))
            .build()
            .also {
                it.play()
                log.write("speaker on rate=${ReplyAudio.SAMPLE_RATE_HZ}")
            }
    }

    private fun close() {
        val out = track ?: return
        track = null
        out.pause()
        out.flush()
        out.release()
        log.write("speaker off")
    }

    private companion object {
        const val CHUNK_SAMPLES = ReplyAudio.SAMPLE_RATE_HZ / 50
        const val BYTES_PER_SAMPLE = 2
        const val MS_PER_SECOND = 1_000L
        const val IDLE_SECONDS = 5L
    }
}
