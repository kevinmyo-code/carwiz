package app.otto.voice

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.time.TimeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class AudioRecordMicrophone(private val context: Context, private val log: VoiceLog) : Microphone {
    override fun windows(): Flow<AudioWindow> = flow {
        val record = open()
        try {
            val effects = MicEffects.attach(record.audioSessionId, log)
            try {
                record.startRecording()
                log.write("mic on rate=${AudioWindow.SAMPLE_RATE_HZ} window=${AudioWindow.SAMPLES}")
                while (true) emit(AudioWindow(record.readWindow(), TimeSource.Monotonic.markNow()))
            } finally {
                effects.release()
            }
        } finally {
            record.stop()
            record.release()
            log.write("mic off")
        }
    }.flowOn(Dispatchers.IO)

    private fun open(): AudioRecord {
        val allowed = context.checkSelfPermission(MIC_PERMISSION) == PackageManager.PERMISSION_GRANTED
        check(allowed) { "the microphone permission is not granted" }
        val minBytes = AudioRecord.getMinBufferSize(AudioWindow.SAMPLE_RATE_HZ, CHANNEL, ENCODING)
        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            AudioWindow.SAMPLE_RATE_HZ,
            CHANNEL,
            ENCODING,
            maxOf(minBytes, AudioWindow.SAMPLES * BYTES_PER_SAMPLE * BUFFERED_WINDOWS),
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            error("the microphone did not open")
        }
        return record
    }

    private fun AudioRecord.readWindow(): ShortArray {
        val pcm = ShortArray(AudioWindow.SAMPLES)
        var filled = 0
        while (filled < pcm.size) {
            val read = read(pcm, filled, pcm.size - filled)
            check(read > 0) { "the microphone read failed with $read" }
            filled += read
        }
        return pcm
    }

    private companion object {
        const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        const val BYTES_PER_SAMPLE = 2
        const val BUFFERED_WINDOWS = 4
    }
}
