package app.otto.voice

sealed interface ConsultGate {
    data class Eligible(val why: ConsultWhy) : ConsultGate

    data class OfferInstead(val ground: ConsultWhy) : ConsultGate

    data class Refused(val reason: ConsultRefusal) : ConsultGate

    companion object {
        const val MOST_IN_A_CALL = 2
        private const val CODES_FOR_AN_OFFER = 2

        private val limits: List<Pair<ConsultRefusal, (ConsultContext) -> Boolean>> = listOf(
            ConsultRefusal.NoCar to { context: ConsultContext -> context.car == CarSnapshot.NoCar },
            ConsultRefusal.TurnCapReached to { context: ConsultContext -> context.consultedThisTurn },
            ConsultRefusal.CallCapReached to { context: ConsultContext -> context.consultsThisCall >= MOST_IN_A_CALL },
        )

        private val offerGrounds: List<Pair<ConsultWhy, (ConsultContext) -> Boolean>> = listOf(
            ConsultWhy.OfferAfterCodes to { context: ConsultContext -> offerOpen(context.car, context.adapter) },
            ConsultWhy.OfferAfterPushback to { context: ConsultContext -> ConsultPhrases.pushesBack(context.userSaid) },
            ConsultWhy.UserAsked to { context: ConsultContext -> ConsultPhrases.deeperLookAsk(context.userSaid) == DeeperLookAsk.Mention },
            ConsultWhy.OfferAfterHardCase to { context: ConsultContext -> context.hardCase != null },
        )

        fun of(context: ConsultContext): ConsultGate =
            limits.firstOrNull { (_, reached) -> reached(context) }?.let { Refused(it.first) }
                ?: Eligible(ConsultWhy.UserAsked).takeIf { ConsultPhrases.deeperLookAsk(context.userSaid) == DeeperLookAsk.Direct }
                ?: context.offeredLastTurn?.let { answered(it, context.userSaid) }
                ?: offerGrounds.firstOrNull { (_, holds) -> holds(context) }?.let { offer(it.first, context) }
                ?: Refused(ConsultRefusal.NoExplicitAsk)

        fun offerOpen(car: CarSnapshot, adapter: AdapterSeen): Boolean =
            adapter.readsThisCar && car is CarSnapshot.Scanned && car.codes.orEmpty().map { it.code }.distinct().size >= CODES_FOR_AN_OFFER

        private fun offer(ground: ConsultWhy, context: ConsultContext): ConsultGate =
            if (context.ottoSpokeThisTurn) Refused(ConsultRefusal.SpokeBeforeOffer) else OfferInstead(ground)

        private fun answered(offer: ConsultWhy, userSaid: String?): ConsultGate =
            if (ConsultPhrases.isPlainYes(userSaid)) Eligible(offer) else Refused(ConsultRefusal.OfferNotAccepted)
    }
}
