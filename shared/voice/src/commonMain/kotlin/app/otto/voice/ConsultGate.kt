package app.otto.voice

sealed interface ConsultGate {
    data class Eligible(val why: ConsultWhy) : ConsultGate

    data class Refused(val reason: ConsultRefusal) : ConsultGate

    companion object {
        const val MOST_IN_A_CALL = 2
        private const val CODES_FOR_AN_OFFER = 2

        private val refusals: List<Pair<ConsultRefusal, (ConsultContext) -> Boolean>> = listOf(
            ConsultRefusal.NoExplicitAsk to { context: ConsultContext -> context.asked.ask == null },
            ConsultRefusal.NoCar to { context: ConsultContext -> context.car == CarSnapshot.NoCar },
            ConsultRefusal.CallCapReached to { context: ConsultContext -> context.consultsThisCall >= MOST_IN_A_CALL },
        )

        fun of(context: ConsultContext): ConsultGate =
            refusals.firstOrNull { (_, applies) -> applies(context) }?.let { Refused(it.first) }
                ?: ConsultWhy.entries.firstOrNull { it.holds(context) }?.let(::Eligible)
                ?: Refused(ConsultRefusal.OfferNotAllowed)

        fun offerOpen(car: CarSnapshot, adapter: AdapterSeen): Boolean =
            adapter is AdapterSeen.ConnectedNow && car is CarSnapshot.Scanned && car.codes.map { it.code }.distinct().size >= CODES_FOR_AN_OFFER
    }
}
