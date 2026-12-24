package app.otto.voice

enum class LineActivity(val talk: Boolean, val conversation: Boolean, val mayLeave: Boolean = false) {
    User(talk = true, conversation = true),
    Otto(talk = true, conversation = false),
    Alert(talk = false, conversation = false),
    Answering(talk = false, conversation = true),
    LookingUp(talk = false, conversation = true, mayLeave = true),
    Quiet(talk = false, conversation = false, mayLeave = true),
}
