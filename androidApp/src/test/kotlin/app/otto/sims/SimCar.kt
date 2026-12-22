package app.otto.sims

data class SimFrame(val code: String, val values: Map<SimPid, Double>)

data class SimMisfires(val thisDrive: List<Int>, val lastTen: List<Int>) {
    init {
        require(thisDrive.isNotEmpty() && thisDrive.size <= MAX_CYLINDERS) { "misfire counts cover 1 to $MAX_CYLINDERS cylinders" }
        require(lastTen.size == thisDrive.size) { "last_ten lists one count per cylinder, as this_drive does" }
    }

    private companion object {
        const val MAX_CYLINDERS = 12
    }
}

data class SimCar(
    val vin: String,
    val stored: List<String>,
    val pending: List<String> = emptyList(),
    val permanent: List<String> = emptyList(),
    val frame: SimFrame? = null,
    val live: Map<SimPid, List<Double>> = emptyMap(),
    val odometerKm: Double? = null,
    val comesBack: List<String> = emptyList(),
    val misfires: SimMisfires? = null,
    val bmwCodes: List<String> = emptyList(),
    private val monitorsIncomplete: Boolean = false,
) {
    init {
        require(vin.length == VIN_LENGTH) { "a VIN has $VIN_LENGTH characters, not ${vin.length}" }
        live.forEach { (pid, values) -> require(values.isNotEmpty()) { "${pid.key} needs at least one value" } }
        (stored + pending + permanent + comesBack + listOfNotNull(frame?.code)).forEach { require(CODE.matches(it)) { "$it is not a trouble code like P0301" } }
        bmwCodes.forEach { require(BMW_CODE.matches(it)) { "$it is not a four-digit BMW engine code like 2A37" } }
    }

    fun after(command: String): SimCar =
        if (command == hex(listOf(CLEAR))) copy(stored = comesBack, pending = emptyList(), frame = null, monitorsIncomplete = true) else this

    fun answer(command: String, gauges: SimGauges): String = when {
        command.startsWith("AT") || command.startsWith("ST") -> adapterAnswer(command)
        HEX.matches(command) -> obdAnswer(command.chunked(2).map { it.toInt(16) }, gauges)
        else -> "?"
    }

    private fun adapterAnswer(command: String): String = when (command) {
        "ATZ", "ATI" -> ADAPTER
        "ATDPN" -> CAN_11_BIT_500K
        "STI" -> "?"
        else -> "OK"
    }

    private fun obdAnswer(request: List<Int>, gauges: SimGauges): String {
        val reply = when (request.first()) {
            LIVE -> liveAnswer(request.getOrNull(1) ?: return "?", gauges)
            FRAME -> frameAnswer(request.getOrNull(1) ?: return "?")
            STORED -> codesAnswer(STORED, stored)
            PENDING -> codesAnswer(PENDING, pending)
            PERMANENT -> codesAnswer(PERMANENT, permanent)
            CLEAR -> listOf(CLEAR + ANSWERED)
            TESTS -> testsAnswer(request.getOrNull(1) ?: return "?")
            BMW_FAULT_MEMORY -> listOf(BMW_FAULT_MEMORY + ANSWERED, bmwCodes.size) + bmwCodes.flatMap { code -> code.chunked(2).map { it.toInt(16) } + BMW_FAULT_PRESENT }
            VEHICLE -> vin.takeIf { request.getOrNull(1) == VIN_PID }?.let { listOf(VEHICLE + ANSWERED, VIN_PID, 1) + it.map(Char::code) }
            else -> null
        }
        return reply?.let(::canLines) ?: NO_DATA
    }

    private fun liveAnswer(pid: Int, gauges: SimGauges): List<Int>? {
        val data = when {
            pid % RANGE == 0 -> bitmap(pid, livePids())
            pid == READINESS -> listOf((if (stored.isEmpty()) 0 else MIL_ON) or stored.size, 0x07, MONITORS, if (monitorsIncomplete) MONITORS else 0x00)
            pid == ODOMETER -> odometerKm?.let { km -> (km * 10).toLong().let { tenths -> (3 downTo 0).map { ((tenths shr (8 * it)) and 0xFF).toInt() } } }
            pid == OXYGEN_SENSORS_PRESENT -> oxygenSensorsPresent()?.let(::listOf)
            else -> live.keys.firstOrNull { it.pid == pid }?.let { shown -> gauges.read(shown)?.let(shown::bytes) }
        } ?: return null
        return listOf(LIVE + ANSWERED, pid) + data
    }

    private fun frameAnswer(pid: Int): List<Int>? {
        val shown = frame ?: return listOf(FRAME + ANSWERED, pid, 0, 0, 0)
        val data = when {
            pid % RANGE == 0 -> bitmap(pid, shown.values.keys.map { it.pid }.toSet() + FRAME_CAUSE)
            pid == FRAME_CAUSE -> codeBytes(shown.code)
            else -> shown.values.entries.firstOrNull { it.key.pid == pid }?.let { it.key.bytes(it.value) }
        } ?: return null
        return listOf(FRAME + ANSWERED, pid, 0) + data
    }

    private fun testsAnswer(monitor: Int): List<Int>? {
        val counts = misfires ?: return null
        val monitors = (0..counts.thisDrive.size).map { ALL_CYLINDERS + it }.toSet()
        if (monitor % RANGE == 0) return bitmap(monitor, monitors)?.let { listOf(TESTS + ANSWERED, monitor) + it }
        if (monitor !in monitors) return null
        val cylinder = monitor - ALL_CYLINDERS
        val thisDrive = if (cylinder == 0) counts.thisDrive.sum() else counts.thisDrive[cylinder - 1]
        val lastTen = if (cylinder == 0) counts.lastTen.sum() else counts.lastTen[cylinder - 1]
        return listOf(TESTS + ANSWERED) + countRecord(monitor, LAST_TEN_AVERAGE, lastTen) + countRecord(monitor, THIS_DRIVE, thisDrive)
    }

    private fun countRecord(monitor: Int, test: Int, count: Int): List<Int> =
        listOf(monitor, test, COUNTS_SCALE, count shr 8, count and 0xFF, 0x00, 0x00, 0xFF, 0xFF)

    private fun codesAnswer(service: Int, codes: List<String>): List<Int> = listOf(service + ANSWERED, codes.size) + codes.flatMap(::codeBytes)

    private fun livePids(): Set<Int> =
        live.keys.map { it.pid }.toSet() + READINESS + listOfNotNull(ODOMETER.takeIf { odometerKm != null }, OXYGEN_SENSORS_PRESENT.takeIf { oxygenSensorsPresent() != null })

    private fun oxygenSensorsPresent(): Int? =
        live.keys.map { it.pid }.mapNotNull(::oxygenSensorPosition).takeIf { it.isNotEmpty() }?.fold(0) { bits, position -> bits or (1 shl position) }

    private fun oxygenSensorPosition(pid: Int): Int? = OXYGEN_SENSOR_PIDS.firstOrNull { pid in it }?.let { pid - it.first }

    private fun bitmap(range: Int, supported: Set<Int>): List<Int>? {
        if (range != 0 && supported.none { it > range }) return null
        val shown = supported.filter { it in range + 1..range + RANGE }.toMutableSet()
        if (supported.any { it > range + RANGE }) shown += range + RANGE
        return (0 until 4).map { byteIndex ->
            (0 until 8).fold(0) { bits, bit -> if (range + byteIndex * 8 + bit + 1 in shown) bits or (0x80 shr bit) else bits }
        }
    }

    private companion object {
        const val VIN_LENGTH = 17
        const val ADAPTER = "ELM327 v1.5"
        const val CAN_11_BIT_500K = "A6"
        const val NO_DATA = "NO DATA"
        const val ANSWERED = 0x40
        const val LIVE = 0x01
        const val FRAME = 0x02
        const val STORED = 0x03
        const val CLEAR = 0x04
        const val PENDING = 0x07
        const val PERMANENT = 0x0A
        const val VEHICLE = 0x09
        const val TESTS = 0x06
        const val BMW_FAULT_MEMORY = 0x18
        const val BMW_FAULT_PRESENT = 0x24
        const val ALL_CYLINDERS = 0xA1
        const val LAST_TEN_AVERAGE = 0x0B
        const val THIS_DRIVE = 0x0C
        const val COUNTS_SCALE = 0x24
        const val VIN_PID = 0x02
        const val READINESS = 0x01
        const val FRAME_CAUSE = 0x02
        const val ODOMETER = 0xA6
        const val OXYGEN_SENSORS_PRESENT = 0x13
        val OXYGEN_SENSOR_PIDS = listOf(0x14..0x1B, 0x24..0x2B)
        const val RANGE = 0x20
        const val MIL_ON = 0x80
        const val MONITORS = 0x65
        const val SINGLE_FRAME_BYTES = 7
        const val FIRST_FRAME_BYTES = 6
        const val NEXT_FRAME_BYTES = 7
        const val SEGMENT_INDICES = 16
        val HEX = Regex("(?:[0-9A-F]{2})+")
        val CODE = Regex("[PCBU][0-3][0-9A-F]{3}")
        val BMW_CODE = Regex("[0-9A-F]{4}")
        val LETTERS = "PCBU"

        fun codeBytes(code: String): List<Int> {
            val digits = code.drop(1).map { it.digitToInt(16) }
            return listOf((LETTERS.indexOf(code[0]) shl 6) or (digits[0] shl 4) or digits[1], (digits[2] shl 4) or digits[3])
        }

        fun canLines(message: List<Int>): String {
            if (message.size <= SINGLE_FRAME_BYTES) return hex(message)
            val segments = listOf(message.take(FIRST_FRAME_BYTES)) + message.drop(FIRST_FRAME_BYTES).chunked(NEXT_FRAME_BYTES)
            val length = message.size.toString(16).uppercase().padStart(3, '0')
            return (listOf(length) + segments.mapIndexed { index, bytes -> "${(index % SEGMENT_INDICES).toString(16).uppercase()}:${hex(bytes)}" }).joinToString("\r")
        }

        fun hex(bytes: List<Int>): String = bytes.joinToString("") { it.toString(16).uppercase().padStart(2, '0') }
    }
}
