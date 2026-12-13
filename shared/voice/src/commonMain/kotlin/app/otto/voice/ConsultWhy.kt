package app.otto.voice

enum class ConsultWhy(val wire: String, private val ask: ConsultAsk, private val ground: (ConsultContext) -> Boolean) {
    UserAsked("user_asked", ConsultAsk.DeeperLook, { true }),
    OfferAfterCodes("offer_after_codes", ConsultAsk.AcceptedOffer, { ConsultGate.offerOpen(it.car, it.adapter) }),
    OfferAfterPushback("offer_after_pushback", ConsultAsk.AcceptedOffer, { it.asked.pushback }),
    ;

    fun holds(context: ConsultContext): Boolean = context.asked.ask == ask && ground(context)
}
