package app.otto.voice

import app.otto.model.UserName

internal object OpeningQuestion {
    private const val FIRST_CAR = "Let's set up your car. What do you drive?"
    private const val FIRST_CAR_NAME_FIRST = "Let's set up your car. First, what should I call you?"
    private const val BEFORE_WE_START = "Before we start,"
    private const val NAME = "what should I call you?"

    fun opening(car: CarSnapshot, name: UserName?, recall: Recall = Recall.Off): Opening =
        of(car, name == UserName.NotAsked)?.let(Opening::OttoAsks)
            ?: Opening.UserLeads(car.called, (name as? UserName.Known)?.text, (recall as? Recall.Known)?.let { followUp(car, it) })

    private fun followUp(car: CarSnapshot, recall: Recall.Known): String? =
        car.ownSetup?.repairToAsk?.let(RepairQuestion::about) ?: car.id?.let { recall.cars[it]?.followUp }

    private fun of(car: CarSnapshot, nameFirst: Boolean): String? = when {
        car == CarSnapshot.NoCar -> if (nameFirst) FIRST_CAR_NAME_FIRST else FIRST_CAR
        nameFirst && car !is CarSnapshot.Guest -> "$BEFORE_WE_START $NAME"
        else -> GapQuestion.ask(car)?.let { "$BEFORE_WE_START $it" }
    }
}
