package app.otto.voice

internal class FirstSentence {
    private val words = ModelWords()
    private val splitter = SentenceSplitter()
    var isWhole = false
        private set

    fun feed(event: ModelEvent) {
        if (isWhole) return
        isWhole = when (event) {
            is ModelEvent.Text -> splitter.feed(words.feed(event.delta))
            ModelEvent.ToolCallStarted, is ModelEvent.ToolCall, is ModelEvent.Finished -> splitter.feed(words.end() + ModelAndTools.LINE_BREAK)
        }.isNotEmpty()
    }
}
