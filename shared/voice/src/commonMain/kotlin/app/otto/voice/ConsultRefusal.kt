package app.otto.voice

enum class ConsultRefusal(val wire: String, val told: String) {
    NoExplicitAsk(
        "no_explicit_ask",
        "Not run: the user did not ask for a deeper look, and none may be offered now. Answer from the car facts you have, and do not offer one.",
    ),
    OfferNotAccepted(
        "offer_not_accepted",
        "Not run: the user did not answer the offer with a plain yes, such as yes or go ahead. Answer what they said from the car facts you have.",
    ),
    SpokeBeforeOffer(
        "spoke_before_offer",
        "Not offered: you spoke before calling this tool, and an offer must be the only thing said on its turn. Finish your answer now, " +
            "and on a later turn call ${OttoTool.Consult.toolName} again without speaking first.",
    ),
    NoCar("no_car", "Not run: there is no car in the app to look into. Help from what the user describes."),
    TurnCapReached("turn_cap", "Not run: a deeper look already ran on this turn. Answer from what it found."),
    CallCapReached(
        "call_cap",
        "Not run: you have taken ${ConsultGate.MOST_IN_A_CALL} deeper looks in this call, the most for one call. " +
            "If the user asked for one, tell them you cannot take another in this call. Answer from what you found.",
    ),
}
