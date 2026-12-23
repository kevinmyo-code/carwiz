package app.otto.voice

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.media.PlaybackParams

class PresentingTrack : AudioTrack(
    callAudioAttributes,
    AudioFormat.Builder()
        .setSampleRate(ReplyAudio.SAMPLE_RATE_HZ)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .build(),
    BUFFER_BYTES,
    MODE_STREAM,
    AudioManager.AUDIO_SESSION_ID_GENERATE,
) {
    var presented: Long? = null
    var head = 0
    val volumes = mutableListOf<Float>()
    private var params = PlaybackParams()

    override fun write(audioData: ShortArray, offsetInShorts: Int, sizeInShorts: Int): Int = sizeInShorts

    override fun getTimestamp(timestamp: AudioTimestamp): Boolean {
        timestamp.framePosition = presented ?: return false
        return true
    }

    override fun getPlaybackHeadPosition(): Int = head

    override fun setVolume(gain: Float): Int {
        volumes += gain
        return SUCCESS
    }

    override fun setPlaybackParams(params: PlaybackParams) {
        this.params = params
    }

    override fun getPlaybackParams(): PlaybackParams = params

    private companion object {
        const val BUFFER_BYTES = 4_096
    }
}
