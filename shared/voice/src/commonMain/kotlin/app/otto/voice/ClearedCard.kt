package app.otto.voice

internal data class ClearedCard(val card: CallCard.Facts, val gone: Set<String>) {
    companion object {
        private const val CLEARED = "Cleared"
        private const val STILL_STORED = "Still stored"
        private const val NOT_CONFIRMED = "Not confirmed"

        fun of(stored: List<String>, outcome: ClearOutcome): ClearedCard? = when (val sent = (outcome as? ClearOutcome.Sent)?.sent) {
            null -> null
            ClearSent.Cleared -> after(stored, emptyList(), CLEARED)
            is ClearSent.CameBack -> after(stored, sent.codes, STILL_STORED)
            ClearSent.Unconfirmed -> ClearedCard(CallCard.Facts(FactTopic.CodesCleared, NOT_CONFIRMED, stored.map { CardLine.Fact(it, NOT_CONFIRMED) }), emptySet())
        }

        private fun after(stored: List<String>, back: List<String>, title: String) = ClearedCard(
            CallCard.Facts(FactTopic.CodesCleared, title, (stored + back).distinct().map { CardLine.Fact(it, if (it in back) STILL_STORED else CLEARED) }),
            gone = stored.toSet() - back.toSet(),
        )
    }
}
