package app.otto.voice

import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap

internal object OpeningQuestion {
    private const val FIRST_CAR = "Let's set up your car. What do you drive?"

    private val missing = mapOf(
        CriticalDetail.Make to "what make and model is your car?",
        CriticalDetail.Model to "what model is your car?",
        CriticalDetail.Year to "what year is your car?",
        CriticalDetail.Engine to "what engine does your car have?",
        CriticalDetail.Fuel to "what fuel does your car take?",
        CriticalDetail.Odometer to "what does your odometer read?",
    )

    fun opening(car: CarSnapshot): Opening = of(car)?.let(Opening::OttoAsks) ?: Opening.UserLeads(car.name)

    private fun of(car: CarSnapshot): String? = when (car) {
        CarSnapshot.NoCar -> FIRST_CAR
        is CarSnapshot.NotScanned -> beforeWeStart(car.setup)
        is CarSnapshot.Scanned -> beforeWeStart(car.setup)
    }

    private fun beforeWeStart(setup: CarSetup): String? = setup.gaps.firstOrNull()?.let { "Before we start, ${question(it)}" }

    private fun question(gap: CriticalGap): String = when (gap) {
        is CriticalGap.Missing -> missing.getValue(gap.detail)
        is CriticalGap.StaleOdometer -> "what does your odometer read now?"
    }
}
