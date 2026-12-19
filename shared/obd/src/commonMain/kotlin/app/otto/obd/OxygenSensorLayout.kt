package app.otto.obd

enum class OxygenSensorLayout(private val banks: Banks?) {
    TwoBanksOfFour(Banks(reportedAt = 0x13, sensorsEach = 4)),
    FourBanksOfTwo(Banks(reportedAt = 0x1D, sensorsEach = 2)),
    Unknown(null),
    ;

    internal fun sensorName(position: Int): String =
        banks?.let { "oxygen sensor bank ${position / it.sensorsEach + 1} sensor ${position % it.sensorsEach + 1}" }
            ?: "oxygen sensor ${position + 1}"

    internal fun shortSensorName(position: Int): String =
        banks?.let { "bank ${position / it.sensorsEach + 1} sensor ${position % it.sensorsEach + 1}" } ?: "sensor ${position + 1}"

    fun sensorAt(bank: Int, sensor: Int): LivePid? = at(bank, sensor, OxygenSignal.Volts).singleOrNull()

    fun lambdaAt(bank: Int, sensor: Int): List<LivePid> = at(bank, sensor, OxygenSignal.Lambda)

    private fun at(bank: Int, sensor: Int, signal: OxygenSignal): List<LivePid> =
        banks?.takeIf { bank >= 1 && sensor in 1..it.sensorsEach }?.let { banks ->
            val position = (bank - 1) * banks.sensorsEach + sensor - 1
            LivePid.entries.filter { pid -> (pid.naming as? OxygenSensorAt)?.let { it.position == position && it.signal == signal } == true }
        }.orEmpty()

    internal class Banks(val reportedAt: Int, val sensorsEach: Int)

    internal companion object {
        fun reportedIn(supported: Set<Int>): OxygenSensorLayout =
            entries.filter { it.banks?.reportedAt in supported }.singleOrNull() ?: Unknown
    }
}
