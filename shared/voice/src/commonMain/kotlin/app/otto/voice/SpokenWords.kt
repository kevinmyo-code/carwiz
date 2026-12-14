package app.otto.voice

internal fun spokenWords(text: String): List<String> =
    text.lowercase().replace("'", "").replace("’", "").split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
