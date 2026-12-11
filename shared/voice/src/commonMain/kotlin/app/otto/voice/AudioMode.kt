package app.otto.voice

enum class AudioMode(val spoken: Boolean) {
    Speaker(spoken = true),
    Earpiece(spoken = true),
    ChatOnly(spoken = false),
}
