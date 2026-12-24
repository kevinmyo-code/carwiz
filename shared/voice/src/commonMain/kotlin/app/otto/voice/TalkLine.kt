package app.otto.voice

data class TalkLine(val who: Who, val said: String) {
    enum class Who(val wire: String) {
        Owner("owner"),
        Otto("otto"),
    }
}
