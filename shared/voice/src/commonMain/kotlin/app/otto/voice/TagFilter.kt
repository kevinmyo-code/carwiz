package app.otto.voice

class TagFilter {
    private var inTag = false

    fun feed(words: String): String = buildString {
        for (char in words) {
            when {
                char == OPEN -> inTag = true
                char == CLOSE && inTag -> inTag = false
                !inTag -> append(char)
            }
        }
    }

    private companion object {
        const val OPEN = '['
        const val CLOSE = ']'
    }
}
