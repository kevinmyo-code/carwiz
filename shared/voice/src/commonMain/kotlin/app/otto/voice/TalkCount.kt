package app.otto.voice

class TalkCount {
    var shownChars = 0
        private set
    var spokenChars = 0
        private set

    fun shown(text: String) {
        shownChars += text.length
    }

    fun spoken(chars: Int) {
        spokenChars += chars
    }
}
