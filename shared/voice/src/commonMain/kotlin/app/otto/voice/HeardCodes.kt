package app.otto.voice

internal data class HeardCodes(
    private val said: List<SaidWords> = emptyList(),
    private val heard: Int? = null,
    private val added: Set<String> = emptySet(),
) {
    fun said(deck: CardDeck, words: String, from: Int, on: CarOnCall): Pair<CardDeck, HeardCodes> {
        val kept = if (deck.owner == on.owner) this else HeardCodes(heard = heard)
        return kept.copy(said = kept.said + SaidWords(words, from, on)).settled(deck.ownedBy(on.owner))
    }

    fun heard(deck: CardDeck, chars: Int): Pair<CardDeck, HeardCodes> = copy(heard = chars).settled(deck)

    private fun settled(deck: CardDeck): Pair<CardDeck, HeardCodes> {
        val ours = said.filter { it.on.owner == deck.owner }
        val now = ours.map { piece -> piece.copy(shown = CodeMention.named(piece.heardPart(heard), piece.on.car)) }
        val stillNamed = now.flatMap { it.shown }.map { it.code }.toSet()
        val unheard = added.filterNot { it in stillNamed }.toSet()
        val withoutUnheard = unheard.fold(deck, CardDeck::without)
        val fresh = ours.zip(now).flatMap { (before, after) -> after.shown.filterNot { it in before.shown } }
        val newlyAdded = fresh.map { it.code }.filter { code -> withoutUnheard.cards.none { it is CallCard.TroubleCode && it.subject == code } }
        val shown = fresh.fold(withoutUnheard) { next, code -> next.showing(CallCard.TroubleCode(code.code, code.meaning, code.pendingOnly)) }
        return shown to copy(said = now, added = added - unheard + newlyAdded)
    }

    data class SaidWords(val words: String, val from: Int, val on: CarOnCall, val shown: List<CarCode> = emptyList()) {
        fun heardPart(chars: Int?): String = if (chars == null) words else words.take((chars - from).coerceIn(0, words.length))
    }

    companion object {
        val TurnStart = HeardCodes()
    }
}
