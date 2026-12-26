package app.otto.voice

data class CardDeck(val cards: List<CallCard>, val front: Int, val shows: Int, val owner: CardOwner = CardOwner.NoCar, val voice: OttoVoice = OttoVoice.Standard) {
    val shown: CallCard? get() = cards.getOrNull(front)
    val webPages: List<CallCard.WebPages> get() = cards.filterIsInstance<CallCard.WebPages>()

    val openReport: CallCard.Report? get() = cards.firstNotNullOfOrNull { it as? CallCard.Report }?.takeIf { it.state == ReportState.Asking || it.state == ReportState.Sending }

    fun showing(card: CallCard): CardDeck {
        val at = cards.indexOfFirst { it.subject == card.subject && it::class == card::class }
        val next = if (at < 0) cards + card else cards.mapIndexed { index, held -> if (index == at) card else held }
        return copy(cards = next, front = if (at < 0) next.lastIndex else at, shows = if (at >= 0 && card is CallCard.TroubleCode) shows else shows + 1)
    }

    fun ownedBy(car: CardOwner): CardDeck {
        if (car == owner) return this
        val kept = cards.filterNot { it.ownedByCar }
        val gone = kept.size != cards.size
        return copy(cards = kept, front = if (gone) kept.lastIndex else front, shows = if (gone) shows + 1 else shows, owner = car)
    }

    fun without(code: String): CardDeck {
        val kept = cards.filterNot { it is CallCard.TroubleCode && it.subject == code }
        return if (kept.size == cards.size) this else copy(cards = kept, front = kept.lastIndex, shows = shows + 1)
    }

    fun withoutCleared(codes: Set<String>): CardDeck {
        if (codes.isEmpty()) return this
        val listsCodes = setOf(FactTopic.Car, FactTopic.CarFound)
        val kept = cards.filterNot { it is CallCard.TroubleCode && it.code in codes || it is CallCard.Facts && it.topic in listsCodes }
        return copy(cards = kept, front = kept.lastIndex)
    }

    fun refreshed(live: LiveWindow): CardDeck = gauges { GaugeLook.of(live, it.name) }

    fun withoutReport(): CardDeck {
        val kept = cards.filterNot { it is CallCard.Report }
        return if (kept.size == cards.size) this else copy(cards = kept, front = kept.lastIndex, shows = shows + 1)
    }

    fun ended(): CardDeck = gauges { GaugeReading.CallEnded }.let { deck ->
        deck.copy(cards = deck.cards.map { if (it is CallCard.Report) it.callEnded() else it })
    }

    private fun gauges(reading: (CallCard.Gauge) -> GaugeReading): CardDeck =
        copy(cards = cards.map { card -> if (card is CallCard.Gauge) card.copy(reading = reading(card)) else card })

    companion object {
        val Empty = CardDeck(emptyList(), front = -1, shows = 0)
    }
}
