package app.otto.obd

import app.otto.model.Vin

enum class CodeKind(internal val service: Int) {
    Stored(0x03),
    Pending(0x07),
    Permanent(0x0A),
}

class Car internal constructor(
    private val elm: Elm327,
    val protocol: ObdProtocol?,
) {
    private val noDataMeansAsleep = protocol?.isCan != true

    suspend fun vin(): Reading<Vin> = ask(listOf(0x09, 0x02)).decode(::vinOf).logged("VIN")

    suspend fun codes(kind: CodeKind): Reading<List<DtcCode>> {
        val protocol = protocol ?: return Reading.NotRead.ProtocolUnknown.logged("$kind codes")
        return ask(listOf(kind.service)).decode { messages ->
            messages.flatMap { codesIn(it, protocol.isCan) }.distinct()
        }.logged("$kind codes")
    }

    suspend fun readiness(): Reading<Readiness> = ask(listOf(0x01, 0x01)).decode(::readinessOf).logged("readiness")

    private suspend fun ask(request: List<Int>) = elm.request(request, noDataMeansAsleep = noDataMeansAsleep)

    private fun <T> Reading<T>.logged(what: String): Reading<T> = also { elm.log("read $what: $it") }
}

private const val VIN_LENGTH = 17
private const val VIN_ITEM_COUNT = 1
private const val LEGACY_VIN_LINES = 5
private const val LEGACY_VIN_LINE_BYTES = 4
private val PRINTABLE = 0x20..0x7E

private fun codesIn(message: List<Int>, can: Boolean): List<DtcCode> {
    val payload = message.drop(1)
    val codeBytes = if (can) payload.drop(1).take(2 * (payload.firstOrNull() ?: 0)) else payload
    return codeBytes.chunked(2)
        .filter { it.size == 2 && (it[0] != 0 || it[1] != 0) }
        .map { DtcCode.of(it[0], it[1]) }
}

private fun vinOf(messages: List<List<Int>>): Vin? {
    val candidates = messages.mapNotNull(::vinInMessage).ifEmpty { legacyVins(messages) }
    return candidates.mapNotNull(::validVin).distinct().singleOrNull()
}

private fun vinInMessage(message: List<Int>): String? {
    val afterMarker = message.drop(2)
    val items = if (afterMarker.size > VIN_LENGTH && afterMarker.first() == VIN_ITEM_COUNT) afterMarker.drop(1) else afterMarker
    val vin = items.dropWhile { it == 0 }
    return if (vin.size < VIN_LENGTH) null else ascii(vin.take(VIN_LENGTH))
}

private fun legacyVins(messages: List<List<Int>>): List<String> {
    val units = mutableListOf<MutableMap<Int, List<Int>>>(mutableMapOf())
    for (message in messages.filter { it.size == 3 + LEGACY_VIN_LINE_BYTES && it[2] in 1..LEGACY_VIN_LINES }) {
        if (message[2] in units.last()) units += mutableMapOf<Int, List<Int>>()
        units.last()[message[2]] = message.drop(3)
    }
    return units.filter { it.size == LEGACY_VIN_LINES }
        .mapNotNull { lines -> ascii(lines.entries.sortedBy { it.key }.flatMap { it.value }.dropWhile { it == 0 }) }
}

private fun ascii(bytes: List<Int>): String? =
    if (bytes.all { it in PRINTABLE }) bytes.joinToString("") { it.toChar().toString() } else null

private fun validVin(text: String): Vin? = Vin.parse(text)?.takeIf { text.toSet().size > 1 }
