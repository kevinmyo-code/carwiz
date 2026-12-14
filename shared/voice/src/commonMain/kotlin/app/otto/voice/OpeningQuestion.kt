package app.otto.voice

internal object OpeningQuestion {
    private const val FIRST_CAR = "Let's set up your car. What do you drive?"

    fun opening(car: CarSnapshot): Opening = of(car)?.let(Opening::OttoAsks) ?: Opening.UserLeads(car.takeUnless { it is CarSnapshot.Guest }?.name)

    private fun of(car: CarSnapshot): String? = when (car) {
        CarSnapshot.NoCar -> FIRST_CAR
        else -> GapQuestion.first(car)?.let { "Before we start, ${GapQuestion.of(it)}" }
    }
}
