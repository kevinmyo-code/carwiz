package app.otto.obd

enum class OxygenSensorLayout(private val banks: Banks?) {
    TwoBanksOfFour(Banks(reportedAt = 0x13, sensorsEach = 4)),
    FourBanksOfTwo(Banks(reportedAt = 0x1D, sensorsEach = 2)),
    Unknown(null),
    ;

    internal fun sensorName(position: Int): String =
        banks?.let { "oxygen sensor bank ${position / it.sensorsEach + 1} sensor ${position % it.sensorsEach + 1}" }
            ?: "oxygen sensor ${position + 1}"

    internal class Banks(val reportedAt: Int, val sensorsEach: Int)

    internal companion object {
        fun reportedIn(supported: Set<Int>): OxygenSensorLayout =
            entries.filter { it.banks?.reportedAt in supported }.singleOrNull() ?: Unknown
    }
}
