package app.otto.voice

internal sealed interface Greeting {
    fun said(opening: Opening): String?

    data class Hello(val words: String) : Greeting {
        override fun said(opening: Opening): String? = words.takeIf { opening is Opening.OttoAsks }
    }

    data class Offer(val words: String) : Greeting {
        override fun said(opening: Opening): String? = words.takeIf { opening is Opening.UserLeads }
    }

    data class CarOffer(val before: String, val after: String) : Greeting {
        override fun said(opening: Opening): String? =
            (opening as? Opening.UserLeads)?.car?.takeIf(String::isNotBlank)?.let { "$before$it$after" }
    }
}
