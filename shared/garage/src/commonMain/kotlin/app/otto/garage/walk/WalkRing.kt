package app.otto.garage.walk

import app.otto.garage.CarSide
import kotlin.math.roundToInt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val SLOTS = 36
const val SLOT_DEGREES = 360.0 / SLOTS

@Serializable
enum class WalkRing(val pitch: ClosedFloatingPointRange<Double>) {
    @SerialName("low")
    Low(-12.0..24.0),

    @SerialName("eye")
    Eye(-34.0..4.0),

    @SerialName("high")
    High(-65.0..-14.0),
    ;

    fun photoName(slot: Int): String = "${name.lowercase()}-${slot.toString().padStart(3, '0')}.jpg"
}

enum class WalkWay(internal val step: Int) { Left(1), Right(-1) }

private val clockwiseFromAbove = listOf(CarSide.Front, CarSide.Passenger, CarSide.Back, CarSide.Driver)
private const val SIDE_DEGREES = 360.0 / 4

internal fun sideAt(slot: Int): CarSide = clockwiseFromAbove[((slot * SLOT_DEGREES + SIDE_DEGREES / 2) / SIDE_DEGREES).toInt() % clockwiseFromAbove.size]

internal fun slotAt(bearing: Double): Int = (bearing / SLOT_DEGREES).roundToInt().mod(SLOTS)

internal fun bearingFrom(start: Double, heading: Double): Double = (heading - start).mod(360.0)

internal fun turnBetween(from: Double, to: Double): Double = (to - from + 180.0).mod(360.0) - 180.0
