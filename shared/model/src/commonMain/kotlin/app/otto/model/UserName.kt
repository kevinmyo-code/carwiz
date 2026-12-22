package app.otto.model

sealed interface UserName {
    data object NotAsked : UserName

    data object Declined : UserName

    data class Known(val text: String) : UserName

    companion object {
        const val MOST_CHARS = 40

        fun heard(words: String): Known? = words.trim().takeIf { it.isNotEmpty() && it.length <= MOST_CHARS }?.let(::Known)

        fun typed(text: String): UserName? = if (text.isBlank()) Declined else heard(text)
    }
}
