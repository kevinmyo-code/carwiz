package app.otto.voice

enum class ConsultRefusal(val wire: String, val told: String) {
    NoExplicitAsk(
        "no_explicit_ask",
        "Not run: the user did not ask for a deeper look, and none may be offered now. Answer from the car facts you have, and do not offer one.",
    ),
    OfferNotAccepted(
        "offer_not_accepted",
        "Not run: the user did not say yes to the deeper look you offered. Answer from the car facts you have, and do not offer it again now.",
    ),
    NoCar("no_car", "Not run: there is no car in the app to look into. Help from what the user describes."),
    AlreadyRunning("already_running", "Not run: a deeper look is already running in this call. Wait for its answer, and do not ask for another."),
    CallCapReached(
        "call_cap",
        "Not run: you have taken ${ConsultGate.MOST_IN_A_CALL} deeper looks in this call, the most for one call. Answer from what you found.",
    ),
}
