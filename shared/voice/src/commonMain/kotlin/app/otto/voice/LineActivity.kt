package app.otto.voice

enum class LineActivity(val talk: Boolean, val conversation: Boolean) {
    User(talk = true, conversation = true),
    Otto(talk = true, conversation = false),
    Alert(talk = false, conversation = false),
    Answering(talk = false, conversation = true),
    Quiet(talk = false, conversation = false),
}
