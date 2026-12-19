package app.otto.gemini

import app.otto.voice.LiveConnection
import app.otto.voice.LiveSetup
import app.otto.voice.SpeechToSpeech
import app.otto.voice.VoiceLog

class GeminiLiveVoice(private val sockets: LiveSockets, private val log: VoiceLog) : SpeechToSpeech {
    override fun open(setup: LiveSetup): LiveConnection = GeminiLiveConnection(sockets, setup, log).also { it.connect() }
}
