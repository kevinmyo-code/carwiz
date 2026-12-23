package app.otto.voice

internal class FirstSentence {
    private val tag = ToneTag()
    private val splitter = SentenceSplitter()
    var isWhole = false
        private set

    fun feed(event: ModelEvent) {
        if (isWhole) return
        isWhole = when (event) {
            is ModelEvent.Text -> splitter.feed(tag.feed(event.delta)).isNotEmpty()
            ModelEvent.ToolCallStarted, is ModelEvent.ToolCall, is ModelEvent.Finished -> endsWords()
        }
    }

    private fun endsWords(): Boolean = splitter.feed(tag.end()).isNotEmpty() || splitter.flush() != null
}
