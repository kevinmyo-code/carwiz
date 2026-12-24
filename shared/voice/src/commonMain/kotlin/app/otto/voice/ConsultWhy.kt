package app.otto.voice

enum class ConsultWhy(val wire: String) {
    UserAsked("user_asked"),
    OfferAfterCodes("offer_after_codes"),
    OfferAfterPushback("offer_after_pushback"),
    OfferAfterHardCase("offer_after_hard_case"),
    OfferInOwnWords("offer_in_own_words"),
}
