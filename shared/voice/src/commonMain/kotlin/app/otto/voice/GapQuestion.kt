package app.otto.voice

import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap

internal object GapQuestion {
    private val missing = mapOf(
        CriticalDetail.Make to "what make and model is your car?",
        CriticalDetail.Model to "what model is your car?",
        CriticalDetail.Year to "what year is your car?",
        CriticalDetail.Engine to "what engine does your car have?",
        CriticalDetail.Fuel to "what fuel does your car take?",
        CriticalDetail.Odometer to "what does your odometer read?",
    )

    private const val STALE_ODOMETER = "what does your odometer read now?"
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
