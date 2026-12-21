package app.otto.obd

private const val RESPONSE_OFFSET = 0x40
internal const val NEGATIVE_RESPONSE = 0x7F
internal const val RESPONSE_PENDING = 0x78
private const val SEGMENT_INDICES = 16
private val ADAPTER_ERRORS = listOf("UNABLE TO CONNECT", "BUS BUSY", "BUFFER FULL", "STOPPED", "LV RESET", "ACT ALERT", "ERR")
private val LENGTH_LINE = Regex("[0-9A-F]{3}")
private val SEGMENT_LINE = Regex("([0-9A-F]):((?:[0-9A-F]{2})*)")
private val DATA_LINE = Regex("(?:[0-9A-F]{2})+")

internal fun replyLines(raw: String, command: String): List<String> {
    val lines = raw.split('\r', '\n').map(String::trim).filter(String::isNotEmpty)
    val echoed = lines.firstOrNull()?.let(::compact) == compact(command)
    return lines.drop(if (echoed) 1 else 0).filterNot { line ->
        val upper = line.uppercase()
        upper.startsWith("SEARCHING") || (upper.startsWith("BUS INIT") && "ERR" !in upper)
    }
}

internal fun List<String>?.isOk(): Boolean = this?.any { it.equals("OK", ignoreCase = true) } == true

internal fun List<String>?.text(): String? =
    this?.takeIf { it.isNotEmpty() && "?" !in it }?.joinToString(" ")

internal fun obdReply(lines: List<String>, request: List<Int>): Reading<List<List<Int>>> {
    val response = listOf(request.first() + RESPONSE_OFFSET) + request.drop(1)
    val messages = messages(lines)
    val answers = messages.filter { it.take(response.size) == response }
    val upper = lines.map(String::uppercase)
    return when {
        answers.isNotEmpty() -> Reading.Read(answers)
        upper.any { "NO DATA" in it } -> Reading.NotRead.NoData
        messages.any { it.take(2) == listOf(NEGATIVE_RESPONSE, request.first()) } -> Reading.NotRead.NoData
        "?" in upper -> Reading.NotRead.Rejected
        else -> adapterErrorIn(lines) ?: Reading.NotRead.Garbled
    }
}

internal fun adapterErrorIn(lines: List<String>): Reading.NotRead.AdapterError? =
    lines.map(String::uppercase).firstOrNull { line -> ADAPTER_ERRORS.any { it in line } }?.let(Reading.NotRead::AdapterError)

private class Assembly(val length: Int) {
    val bytes = mutableListOf<Int>()
    var nextIndex = 0
}

internal fun messages(lines: List<String>): List<List<Int>> {
    val complete = mutableListOf<List<Int>>()
    val open = mutableListOf<Assembly>()
    for (line in lines.map(::compact)) {
        val segment = SEGMENT_LINE.matchEntire(line)
        when {
            LENGTH_LINE.matches(line) -> open += Assembly(line.toInt(16))
            segment != null -> {
                val index = segment.groupValues[1].toInt(16)
                val assembly = open.firstOrNull { it.nextIndex == index } ?: continue
                assembly.bytes += hexBytes(segment.groupValues[2])
                assembly.nextIndex = (index + 1) % SEGMENT_INDICES
                if (assembly.bytes.size >= assembly.length) {
                    open -= assembly
                    complete += assembly.bytes.take(assembly.length)
                }
            }
            DATA_LINE.matches(line) -> complete += hexBytes(line)
        }
    }
    return complete
}

private fun compact(text: String): String = text.filterNot(Char::isWhitespace).uppercase()

private fun hexBytes(hex: String): List<Int> = hex.chunked(2).map { it.toInt(16) }

internal fun Int.hexByte(): String = toString(16).uppercase().padStart(2, '0')
