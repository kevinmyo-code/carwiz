package app.otto.voice

enum class ConsultRefusal(val wire: String, val told: String) {
    NoExplicitAsk(
        "no_explicit_ask",
        "Not run: the user did not ask for a deeper look, and none may be offered now. Answer from the car facts you have, and do not offer one.",
    ),
    NoOfferMade(
        "no_offer_made",
        "Not run: this tool did not tell you to offer a deeper look on your last turn, so there is no yes to accept. Answer from the car facts you have.",
    ),
    NoCar("no_car", "Not run: there is no car in the app to look into. Help from what the user describes."),
    CallCapReached(
        "call_cap",
        "Not run: you have taken ${ConsultGate.MOST_IN_A_CALL} deeper looks in this call, the most for one call. Answer from what you found.",
    ),
}
