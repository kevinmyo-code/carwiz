package app.otto.voice

enum class ConsultRefusal(val wire: String, val told: String) {
    NoExplicitAsk(
        "no_explicit_ask",
        "Not done: a deeper look runs only when the user asks for one or says yes to your offer. Answer from the car facts you have.",
    ),
    NoCar("no_car", "Not done: there is no car in the app to look into. Help from what the user describes."),
    CallCapReached(
        "call_cap",
        "Not done: you have taken ${ConsultGate.MOST_IN_A_CALL} deeper looks in this call, the most for one call. Answer from what you found.",
    ),
    OfferNotAllowed(
        "offer_not_allowed",
        "Not done: you may offer a deeper look only when the car facts say one is open, or after the user pushes back on your answer. " +
            "Answer from the car facts you have.",
    ),
}
