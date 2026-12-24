package app.otto.voice

internal object ConsultPhrases {
    private val asks = listOf(
        "deeper look", "deeper dive", "deep dive", "dig deeper", "look deeper", "closer look", "look closer", "second opinion",
        "look into it properly", "look into this properly", "look into it more", "proper look",
    ).map(::words)
    private val negations = setOf("no", "not", "dont", "never", "nope", "nah", "without", "didnt", "doesnt", "wont", "cant")
    private val questionLeads = listOf("do i", "do we", "should", "is", "whats", "what", "how", "why", "does").map(::words)
    private val requestLeads = listOf(
        "can you", "could you", "would you", "will you", "please", "id like", "i want", "get me", "give me", "lets", "go ahead and",
        "yes", "yeah", "ok", "okay", "sure",
    ).map(::words)
    private val requestVerbs = setOf("take", "do", "get", "give", "have", "dig", "look", "run", "try")
    private val offerLeads = listOf("want me to", "want a", "do you want", "would you like", "shall i", "should i").map(::words)
    private val offersOfTheLineBefore = setOf(
        "want me to", "want me to go ahead", "want me to do it", "want me to do that", "want me to run it", "want me to try", "shall i", "should i", "should i go ahead", "shall i go ahead",
    )
    private const val MOST_WORDS_IN_A_BARE_ASK = 3
    private val pushbacks = listOf(
        "are you sure", "you sure", "dont think thats right", "dont think so", "thats not right", "doesnt sound right", "i doubt",
    ).map(::words)
    private val yeses = setOf("yes", "yeah", "yep", "yes please", "sure", "go ahead", "do it", "please do", "ok go ahead", "yes go ahead", "yeah go ahead", "yes do it")

    fun mentionsADeeperLook(said: String?): Boolean = said?.let { holdsAny(words(it), asks) } ?: false

    fun deeperLookAsk(said: String?): DeeperLookAsk? {
        val mentions = said?.split(Regex("[.?!]"))?.map(::words)?.filter { holdsAny(it, asks) && it.none(negations::contains) } ?: return null
        return when {
            mentions.any(::requests) -> DeeperLookAsk.Direct
            mentions.isNotEmpty() -> DeeperLookAsk.Mention
            else -> null
        }
    }

    fun offersADeeperLook(ottoSaid: String): Boolean {
        val sentences = ottoSaid.trim().takeIf { it.endsWith("?") }?.split(Regex("[.?!\\n]"))?.map(::words)?.filter { it.isNotEmpty() } ?: return false
        val question = sentences.last()
        val before = sentences.dropLast(1).lastOrNull().orEmpty()
        return when {
            "or" in question -> false
            question.joinToString(" ") in offersOfTheLineBefore -> holdsAny(before, asks) && before.none(negations::contains)
            else -> holdsAny(question, asks) && holdsAny(question, offerLeads)
        }
    }

    fun pushesBack(said: String?): Boolean = said?.let { holdsAny(words(it), pushbacks) } ?: false

    fun isPlainYes(said: String?): Boolean = said?.let { words(it).joinToString(" ") } in yeses

    private fun requests(sentence: List<String>): Boolean =
        !opensWithAny(sentence, questionLeads) &&
            (opensWithAny(sentence, requestLeads) || sentence.first() in requestVerbs || sentence.size <= MOST_WORDS_IN_A_BARE_ASK)

    private fun opensWithAny(sentence: List<String>, leads: List<List<String>>): Boolean = leads.any { sentence.take(it.size) == it }

    private fun holdsAny(heard: List<String>, phrases: List<List<String>>): Boolean =
        phrases.any { phrase -> (0..heard.size - phrase.size).any { heard.subList(it, it + phrase.size) == phrase } }

    private fun words(text: String): List<String> = spokenWords(text)
}
