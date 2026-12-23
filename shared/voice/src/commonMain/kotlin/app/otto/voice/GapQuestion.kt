package app.otto.voice

import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap

internal object GapQuestion {
    private val missing = mapOf(
        CriticalDetail.Make to "what make and model is the car?",
        CriticalDetail.Model to "what model is it?",
        CriticalDetail.Year to "what year is the car?",
        CriticalDetail.Engine to "do you know which engine it has?",
        CriticalDetail.Fuel to "what does it run on, gas, diesel, or something else?",
        CriticalDetail.Odometer to "what's the odometer at?",
    )

    private const val STALE_ODOMETER = "what's the odometer at now?"
    private const val READ_FIRST = "is your adapter plugged in? I can read the rest from your car."

    fun of(gap: CriticalGap): String = when (gap) {
        is CriticalGap.Missing -> missing.getValue(gap.detail)
        is CriticalGap.StaleOdometer -> STALE_ODOMETER
    }

    fun ask(car: CarSnapshot): String? = if (readFirst(car).isNotEmpty()) READ_FIRST else first(car)?.let(::of)

    fun inSetup(car: CarSnapshot): Boolean = car == CarSnapshot.NoCar || first(car) != null

    fun first(car: CarSnapshot): CriticalGap? = when (car) {
        CarSnapshot.NoCar, is CarSnapshot.Guest -> null
        is CarSnapshot.NotScanned -> car.setup.gaps.firstOrNull()
        is CarSnapshot.Scanned -> car.setup.gaps.firstOrNull()
    }

    fun readFirst(car: CarSnapshot): List<CriticalDetail> = when (car) {
        CarSnapshot.NoCar, is CarSnapshot.Guest -> emptyList()
        is CarSnapshot.NotScanned -> car.setup.readFirst
        is CarSnapshot.Scanned -> car.setup.readFirst
    }
}
