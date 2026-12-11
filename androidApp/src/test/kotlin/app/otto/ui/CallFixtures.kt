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

    override fun route(mode: AudioMode): Boolean {
        routed += mode
        return true
    }

    override fun release() {
        routed += null
    }
}

class BrokenSpeaker : Speaker {
    override val playing: Boolean get() = error("the speaker failed")

    override fun play(clip: Clip) = error("the speaker failed")

    override fun play(audio: ReplyAudio) = error("the speaker failed")

    override fun stop() = Unit
}
