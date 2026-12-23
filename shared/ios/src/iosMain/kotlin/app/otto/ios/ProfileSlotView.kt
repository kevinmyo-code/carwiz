package app.otto.ios

import app.otto.voice.PreferredShop
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.RepairBudget

class ProfileSlotView internal constructor(internal val slot: ProfileSlot, answer: ProfileAnswer?) {
    val key: String = slot.name
    val answer: String? = answer?.shown
    val choices: List<ProfileChoiceView> = slot.choices.map { ProfileChoiceView(it, picked = it == answer) }
    val budget: Int? = (answer as? RepairBudget)?.amount
    val shop: String? = (answer as? PreferredShop)?.name
    val shopPlace: String? = (answer as? PreferredShop)?.place
}

class ProfileChoiceView internal constructor(internal val choice: ProfileChoice, val picked: Boolean) {
    val key: String = choice.wire
    val words: String = choice.shown
}
