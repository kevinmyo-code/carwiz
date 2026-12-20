package app.otto.voice

internal object AdapterTalk {
    private val named = AdapterPicks.proposed.associateWith { Regex("\\b${Regex.escape(it.name.substringBefore(' '))}\\b", RegexOption.IGNORE_CASE) }
    private val buying = Regex("\\$|\\b(amazon|dollars?|buy|price|costs?|screen)\\b", RegexOption.IGNORE_CASE)

    fun told(words: String): List<AdapterPick> =
        if (buying.containsMatchIn(words)) named.filterValues { it.containsMatchIn(words) }.keys.toList() else emptyList()
}
