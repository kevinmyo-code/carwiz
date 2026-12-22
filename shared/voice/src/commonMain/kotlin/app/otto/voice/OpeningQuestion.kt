package app.otto.voice

import app.otto.model.UserName

internal object OpeningQuestion {
    private const val FIRST_CAR = "Let's set up your car. What do you drive?"
    private const val FIRST_CAR_NAME_FIRST = "Let's set up your car. First, what should I call you?"
    private const val BEFORE_WE_START = "Before we start,"
    private const val NAME = "what should I call you?"

    fun opening(car: CarSnapshot, name: UserName?, recall: Recall = Recall.Off): Opening {
        val setup = of(car, name == UserName.NotAsked)
        val known = (name as? UserName.Known)?.text
        val remembers = (recall as? Recall.Known)?.takeIf { setup == null }
        val repair = remembers?.let { car.ownSetup?.repairToAsk }?.let(RepairQuestion::about)
        val followUp = remembers?.let { car.id?.let(it.cars::get)?.followUp }
        return when {
            repair != null -> Opening.UserLeads(car.called, known, repair)
            else -> tellsBuild(car, setup ?: followUp ?: BuildOpening.offer(car), known) ?: setup?.let(Opening::OttoAsks) ?: Opening.UserLeads(car.called, known, followUp)
        }
    }

    private fun tellsBuild(car: CarSnapshot, question: String, name: String?): Opening.TellsBuild? {
        val facts = car.ownSetup?.buildToTell ?: return null
        val id = car.id ?: return null
        return Opening.TellsBuild(id, BuildOpening.build(facts), BuildOpening.codes(car), question, name)
    }

    private fun of(car: CarSnapshot, nameFirst: Boolean): String? = when {
        car == CarSnapshot.NoCar -> if (nameFirst) FIRST_CAR_NAME_FIRST else FIRST_CAR
        nameFirst && car !is CarSnapshot.Guest -> "$BEFORE_WE_START $NAME"
        else -> GapQuestion.ask(car)?.let { "$BEFORE_WE_START $it" }
    }
}
