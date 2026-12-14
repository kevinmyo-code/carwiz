package app.otto.voice

enum class TrainingCopy(val mayBeOnServer: Boolean) {
    Withheld(mayBeOnServer = false),
    Due(mayBeOnServer = true),
    Sent(mayBeOnServer = true),
    Refused(mayBeOnServer = false),
}
