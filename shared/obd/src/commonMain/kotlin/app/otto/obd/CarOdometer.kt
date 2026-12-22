package app.otto.obd

sealed interface CarOdometer {
    data class Kilometres(val value: Double) : CarOdometer

    data object NotSupported : CarOdometer
}

internal const val ODOMETER_PID = 0xA6
private const val ODOMETER_BYTES = 4
private const val TENTHS = 10.0

internal val odometerRanges: List<Int> = (0..ODOMETER_PID step RANGE_SIZE).toList()

internal fun kilometresIn(data: List<Int>): CarOdometer.Kilometres? {
    if (data.size < ODOMETER_BYTES) return null
    val tenths = data.take(ODOMETER_BYTES).fold(0L) { total, byte -> total * 256 + byte }
    return CarOdometer.Kilometres(tenths / TENTHS)
}

internal fun Reading<CarOdometer>.sharesTheMileage(): Boolean = ((this as? Reading.Read)?.value as? CarOdometer.Kilometres)?.let { it.value > 0 } ?: false
