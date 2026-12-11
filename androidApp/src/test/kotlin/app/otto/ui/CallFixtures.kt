package app.otto.ui

import app.otto.voice.AudioMode
import app.otto.voice.AudioRouting
import app.otto.voice.Clip
import app.otto.voice.ReplyAudio
import app.otto.voice.Speaker

class RecordingSpeaker : Speaker {
    val clips = mutableListOf<Clip>()
    override val playing = false

    override fun play(clip: Clip) {
        clips += clip
    }

    override fun play(audio: ReplyAudio) = Unit

    override fun stop() = Unit
}

class RecordingRouting : AudioRouting {
    val routed = mutableListOf<AudioMode?>()

    override fun route(mode: AudioMode) {
        routed += mode
    }

    override fun release() {
        routed += null
    }
}
