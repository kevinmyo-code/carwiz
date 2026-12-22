package app.otto.obd

private const val RESPONSE_OFFSET = 0x40
internal const val NEGATIVE_RESPONSE = 0x7F
internal const val RESPONSE_PENDING = 0x78
private val ADAPTER_ERRORS = listOf("UNABLE TO CONNECT", "BUS BUSY", "BUFFER FULL", "STOPPED", "LV RESET", "ACT ALERT", "ERR")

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

internal fun obdReply(lines: List<String>, request: List<Int>): Reading<CarAnswers> {
    val response = listOf(request.first() + RESPONSE_OFFSET) + request.drop(1)
    val heard = answersIn(lines)
    val answers = heard.messages.filter { it.take(response.size) == response }
    val refusals = heard.messages.filter { it.take(2) == listOf(NEGATIVE_RESPONSE, request.first()) }
    val upper = lines.map(String::uppercase)
    return when {
        answers.isNotEmpty() -> Reading.Read(CarAnswers(answers, heard.whole && refusals.none { it.getOrNull(2) == RESPONSE_PENDING }))
        upper.any { "NO DATA" in it } -> Reading.NotRead.NoData
        refusals.isNotEmpty() -> Reading.NotRead.NoData
        "?" in upper -> Reading.NotRead.Rejected
        else -> adapterErrorIn(lines) ?: Reading.NotRead.Garbled
    }
}

internal fun adapterErrorIn(lines: List<String>): Reading.NotRead.AdapterError? =
    lines.map(String::uppercase).firstOrNull { line -> ADAPTER_ERRORS.any { it in line } }?.let(Reading.NotRead::AdapterError)

internal fun compact(text: String): String = text.filterNot(Char::isWhitespace).uppercase()

internal fun commandFor(request: List<Int>): String = request.joinToString("") { it.hexByte() }

internal fun Int.hexByte(): String = toString(16).uppercase().padStart(2, '0')
