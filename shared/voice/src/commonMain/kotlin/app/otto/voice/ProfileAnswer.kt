package app.otto.voice

sealed interface ProfileAnswer {
    val slot: ProfileSlot
    val words: String
    val shown: String
}

data class RepairBudget(val amount: Int) : ProfileAnswer {
    init {
        require(amount > 0) { "a repair budget must be above zero" }
    }

    override val slot: ProfileSlot get() = ProfileSlot.RepairBudget
    override val words: String get() = "keeps repairs under about $amount"
    override val shown: String get() = "Under about $amount"

    companion object {
        private val wholeAmount = Regex("""\d+|\d{1,3}(?:[, ]\d{3})+""")

        fun typed(text: String): RepairBudget? =
            text.trim { it.isWhitespace() || it.category == CharCategory.CURRENCY_SYMBOL }.takeIf(wholeAmount::matches)?.filter(Char::isDigit)?.toIntOrNull()?.takeIf { it > 0 }?.let(::RepairBudget)
    }
}

data class PreferredShop(val name: String, val place: String?) : ProfileAnswer {
    init {
        require(name.isNotBlank()) { "a preferred shop needs a name" }
        require(place == null || place.isNotBlank()) { "a preferred shop's place is blank" }
    }

    override val slot: ProfileSlot get() = ProfileSlot.PreferredShop
    override val words: String get() = "trusts the shop $shown"
    override val shown: String get() = name + place?.let { ", $it" }.orEmpty()

    companion object {
        fun typed(name: String, place: String): PreferredShop? =
            name.trim().takeIf { it.isNotEmpty() }?.let { PreferredShop(it, place.trim().ifEmpty { null }) }
    }
}
