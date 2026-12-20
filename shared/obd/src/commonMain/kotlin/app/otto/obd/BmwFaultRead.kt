package app.otto.obd

import app.otto.model.Vin
import kotlin.time.Duration
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

private typealias HeldSend = suspend (String, Duration) -> List<String>?

private val DME_ADDRESSING = listOf("ATSH6F1", "ATCEA12", "ATCRA612", "ATFCSH6F1", "ATFCSD12300000", "ATFCSM1", "ATAL")
private val OBD_ADDRESSING = listOf("ATSH7DF", "ATCEA", "ATCRA", "ATFCSM0", "ATNL")
private const val TESTER_ADDRESS = 0xF1
private const val RESPONSE_PENDING = 0x78

private enum class FaultMemoryAsk(val service: BmwFaultService, val request: List<Int>, val reply: List<Int>, val codeBytes: Int) {
    Kwp(BmwFaultService.Kwp2000, listOf(0x18, 0x02, 0xFF, 0xFF), listOf(0x58), codeBytes = 2),
    Uds(BmwFaultService.Uds, listOf(0x19, 0x02, 0x0C), listOf(0x59, 0x02), codeBytes = 3),
    ;

    val command: String = request.joinToString("") { it.hexByte() }
}

private val ANSWER_STARTS = FaultMemoryAsk.entries.map { it.reply.first() }.toSet() + NEGATIVE_RESPONSE

private sealed interface DmeAnswer {
    data class Faults(val read: BmwFaults.Read) : DmeAnswer
    data object Refused : DmeAnswer
    data object Silent : DmeAnswer
    data class Failed(val reason: Reading.NotRead) : DmeAnswer
}

internal fun bmwDmeReadable(vin: Reading<Vin>, protocol: ObdProtocol?): Boolean =
    protocol == ObdProtocol.Can11Bit500k && vin is Reading.Read && vin.value.builtByBmw

internal suspend fun Elm327.bmwEngineFaults(): Reading<BmwFaults> = alone { send ->
    try {
        addressDme(send) ?: faultMemory(send)
    } finally {
        withContext(NonCancellable) { restoreObdAddressing(send) }
    }
}.also { log("read BMW engine faults: $it") }

private suspend fun Elm327.addressDme(send: HeldSend): Reading<BmwFaults>? {
    for (command in DME_ADDRESSING) {
        val reply = send(command, Elm327.AT_REPLY) ?: return Reading.NotRead.TimedOut
        if (!reply.isOk()) {
            log("adapter refused $command, so it cannot reach the BMW engine computer")
            return Reading.Read(BmwFaults.AdapterCannotAddress)
        }
    }
    return null
}

private suspend fun Elm327.restoreObdAddressing(send: HeldSend) {
    val refused = OBD_ADDRESSING.filterNot { send(it, Elm327.AT_REPLY).isOk() }
    if (refused.isNotEmpty()) log("adapter did not confirm OBD addressing after the BMW read: ${refused.joinToString()}")
}

private suspend fun faultMemory(send: HeldSend): Reading<BmwFaults> = when (val kwp = ask(FaultMemoryAsk.Kwp, send)) {
    is DmeAnswer.Faults -> Reading.Read(kwp.read)
    is DmeAnswer.Failed -> kwp.reason
    DmeAnswer.Refused, DmeAnswer.Silent -> when (val uds = ask(FaultMemoryAsk.Uds, send)) {
        is DmeAnswer.Faults -> Reading.Read(uds.read)
        is DmeAnswer.Failed -> uds.reason
        DmeAnswer.Refused -> Reading.Read(BmwFaults.DmeRefused)
        DmeAnswer.Silent -> Reading.Read(if (kwp == DmeAnswer.Refused) BmwFaults.DmeRefused else BmwFaults.DmeSilent)
    }
}

private suspend fun ask(memory: FaultMemoryAsk, send: HeldSend): DmeAnswer {
    val lines = send(memory.command, Elm327.OBD_REPLY) ?: return DmeAnswer.Failed(Reading.NotRead.TimedOut)
    val messages = messages(lines).map(::withoutTesterAddress)
    messages.firstOrNull { it.take(memory.reply.size) == memory.reply }?.let { reply ->
        val faults = faultsIn(reply.drop(memory.reply.size + 1), memory.codeBytes) ?: return DmeAnswer.Failed(Reading.NotRead.Garbled)
        return DmeAnswer.Faults(BmwFaults.Read(memory.service, faults))
    }
    val refusals = messages.filter { it.take(2) == listOf(NEGATIVE_RESPONSE, memory.request.first()) }
    val upper = lines.map(String::uppercase)
    return when {
        refusals.any { it.getOrNull(2) != RESPONSE_PENDING } -> DmeAnswer.Refused
        refusals.isNotEmpty() -> DmeAnswer.Failed(Reading.NotRead.TimedOut)
        upper.any { "NO DATA" in it } -> DmeAnswer.Silent
        "?" in upper -> DmeAnswer.Failed(Reading.NotRead.Rejected)
        else -> DmeAnswer.Failed(adapterErrorIn(lines) ?: Reading.NotRead.Garbled)
    }
}

private fun withoutTesterAddress(message: List<Int>): List<Int> =
    if (message.firstOrNull() == TESTER_ADDRESS && message.getOrNull(1) in ANSWER_STARTS) message.drop(1) else message

private fun faultsIn(records: List<Int>, codeBytes: Int): List<BmwFault>? {
    val faults = records.chunked(codeBytes + 1)
    if (faults.any { it.size != codeBytes + 1 }) return null
    return faults.filter { record -> record.take(codeBytes).any { it != 0 } }
        .map { record -> BmwFault(BmwCode.of(record.take(codeBytes)), record.last()) }
}
