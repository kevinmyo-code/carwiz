package app.otto.voice

enum class AudioMode(val spoken: Boolean) {
    Speaker(spoken = true),
    Handset(spoken = true),
    ChatOnly(spoken = false),
    ;

    fun afterBluetooth(connected: Boolean): AudioMode = when {
        !spoken -> this
        connected -> Handset
        this == Handset -> Speaker
        else -> this
    }
}
