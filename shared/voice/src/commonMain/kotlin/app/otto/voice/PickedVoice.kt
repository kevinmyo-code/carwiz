package app.otto.voice

interface PickedVoice {
    fun read(): String?

    fun keep(key: String)
}
