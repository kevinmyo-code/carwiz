package app.otto.voice

internal class ReportTalk {
    private val turns = ArrayDeque<String>()
    private var opened = false

    fun open() {
        turns.clear()
        opened = true
    }

    fun close() {
        turns.clear()
        opened = false
    }

    fun add(said: String) {
        turns += said
        if (!opened && turns.size > TURNS_BEFORE_AN_ASK) turns.removeFirst()
        while (turns.size > 1 && text(turns).length > FeedbackTool.USER_SAID_CHARS) turns.removeFirst()
    }

    fun text(): String = text(turns).take(FeedbackTool.USER_SAID_CHARS)

    private fun text(turns: List<String>) = turns.joinToString("\n")

    private companion object {
        const val TURNS_BEFORE_AN_ASK = 3
    }
}
