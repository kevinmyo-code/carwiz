package app.otto.voice

fun interface SpeechToSpeech {
    fun open(setup: LiveSetup): LiveConnection
}
