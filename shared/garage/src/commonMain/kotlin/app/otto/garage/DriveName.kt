package app.otto.garage

import app.otto.model.CarId
import kotlin.time.Instant

internal data class DriveName(val carKey: String, val started: Instant) {
    val text: String get() = "$carKey-${started.epochSeconds}$SUFFIX"

    fun isOf(car: CarId): Boolean = carKey == carFileKey(car)

    companion object {
        private const val SUFFIX = ".json"
        private val shape = Regex("([0-9a-f]+)-([0-9]+)\\.json")

        fun of(car: CarId, started: Instant) = DriveName(carFileKey(car), Instant.fromEpochSeconds(started.epochSeconds))

        fun parse(text: String): DriveName? {
            val (key, seconds) = shape.matchEntire(text)?.destructured ?: return null
            return DriveName(key, Instant.fromEpochSeconds(seconds.toLongOrNull() ?: return null))
        }
    }
}
