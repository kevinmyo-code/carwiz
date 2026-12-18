package app.otto.voice

sealed interface ProfileAnswer {
    val slot: ProfileSlot
    val words: String
    val shown: String get() = words.replaceFirstChar { it.uppercaseChar() }
}

data class RepairBudget(val amount: Int) : ProfileAnswer {
    init {
        require(amount > 0) { "a repair budget must be above zero" }
    }

    override val slot: ProfileSlot get() = ProfileSlot.RepairBudget
    override val words: String get() = "keeps repairs under about $amount"
}

data class PreferredShop(val name: String, val place: String?) : ProfileAnswer {
    init {
        require(name.isNotBlank()) { "a preferred shop needs a name" }
        require(place == null || place.isNotBlank()) { "a preferred shop's place is blank" }
    }

    override val slot: ProfileSlot get() = ProfileSlot.PreferredShop
    override val words: String get() = "trusts the shop $name" + place?.let { ", $it" }.orEmpty()
}
