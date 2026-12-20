package app.otto.voice

internal object AdapterTalk {
    private val brands = AdapterPicks.proposed.associateWith { squeezed(it.name.substringBefore(' ')) }
    private val linked = Regex("\\bconnected\\b", RegexOption.IGNORE_CASE)

    fun told(words: String): List<AdapterPick> {
        if (linked.containsMatchIn(words)) return emptyList()
        val said = squeezed(words)
        return brands.filterValues { brand -> brand in said && "your$brand" !in said }.keys.toList()
    }

    private fun squeezed(words: String): String = words.lowercase().filter { it.isLetterOrDigit() }
}
