package app.otto.voice

data class CardDeck(val cards: List<CallCard>, val front: Int, val shows: Int) {
    val shown: CallCard? get() = cards.getOrNull(front)

    fun showing(card: CallCard): CardDeck {
        val at = cards.indexOfFirst { it.subject == card.subject && it::class == card::class }
        val next = if (at < 0) cards + card else cards.mapIndexed { index, held -> if (index == at) card else held }
        return CardDeck(next, if (at < 0) next.lastIndex else at, shows + 1)
    }

    fun refreshed(live: LiveWindow): CardDeck = copy(cards = cards.map { card -> if (card is CallCard.Gauge) card.copy(reading = GaugeLook.of(live, card.name)) else card })

    companion object {
        val Empty = CardDeck(emptyList(), front = -1, shows = 0)
    }
}
