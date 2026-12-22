package app.otto.obd

import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class FakeAdapter(
    private val scope: CoroutineScope,
    var replies: Map<String, String>,
    var delays: Map<String, Duration> = emptyMap(),
    private val echo: Boolean = false,
    private val afterProtocolClose: Map<String, String> = emptyMap(),
    private val afterReset: Map<String, String> = emptyMap(),
    private val dropsOn: String? = null,
    private val onProtocol: Map<String, Map<String, String>> = emptyMap(),
    private val bmwDme: Map<String, String> = emptyMap(),
    private val firstReplies: Map<String, String> = emptyMap(),
    private val rightAfter: Map<String, Map<String, String>> = emptyMap(),
    private val stopsWhenInterrupted: Boolean = true,
) : ByteLink {
    private val output = Channel<ByteArray>(Channel.UNLIMITED)
    private var running: Job? = null
    private var protocolClosed = false
    private var protocol: String? = null
    private val addressing = OBD_ADDRESSING.toMutableMap()
    val sent = mutableListOf<String>()
    var refusesWrites = false
    var silent = false

    override val incoming: Flow<ByteArray> = output.receiveAsFlow()

    fun drop() {
        output.close()
    }

    override suspend fun write(bytes: ByteArray) {
        if (refusesWrites) throw LinkClosedException()
        val typed = bytes.decodeToString()
        if (silent) return
        if (stopsWhenInterrupted && running?.isActive == true) return stopRunning()
        if (!typed.endsWith('\r')) return
        val command = typed.removeSuffix("\r")
        val heardRightAfter = rightAfter[sent.lastOrNull()].takeUnless { command.startsWith("AT") }
        sent += command
        if (command == dropsOn) return drop()
        if (command == "ATPC") protocolClosed = true
        if (command.startsWith("ATTP") || command.startsWith("ATSP")) protocol = command
        val answer = when {
            heardRightAfter != null -> heardRightAfter[command] ?: "NO DATA"
            command.startsWith("AT") || addressing == OBD_ADDRESSING -> onProtocol[protocol]?.get(command)
                ?: afterProtocolClose[command]?.takeIf { protocolClosed }
                ?: afterReset[command]?.takeIf { sent.count { it == "ATZ" } > 1 }
                ?: firstReplies[command]?.takeIf { sent.count { it == command } == 1 }
                ?: replies[command]
                ?: "?"
            addressing == BMW_DME_ADDRESSING -> bmwDme[command] ?: "NO DATA"
            else -> "NO DATA"
        }
        if (answer == "OK") address(command)
        val reply = (if (echo) "$command\r" else "") + answer + "\r\r>"
        running = scope.launch {
            delay(delays[command] ?: Duration.ZERO)
            print(reply)
        }
    }

    private suspend fun stopRunning() {
        running?.cancel()
        print("STOPPED\r\r>")
    }

    private suspend fun print(text: String) = text.encodeToByteArray().toList().chunked(BLE_CHUNK).forEach { output.send(it.toByteArray()) }

    private fun address(command: String) {
        val setting = ADDRESSING_SETTINGS.firstOrNull(command::startsWith) ?: return
        addressing[setting] = command.removePrefix(setting)
    }

    private companion object {
        const val BLE_CHUNK = 20
        val ADDRESSING_SETTINGS = listOf("ATSH", "ATCEA", "ATCRA", "ATFCSM")
        val OBD_ADDRESSING = mapOf("ATSH" to "7DF", "ATCEA" to "", "ATCRA" to "", "ATFCSM" to "0")
        val BMW_DME_ADDRESSING = mapOf("ATSH" to "6F1", "ATCEA" to "12", "ATCRA" to "612", "ATFCSM" to "1")
    }
}

val obdLinkCx = mapOf(
    "ATZ" to "\r\rELM327 v1.4b",
    "ATE0" to "OK",
    "ATL0" to "OK",
    "ATS0" to "OK",
    "ATH0" to "OK",
    "ATSP0" to "OK",
    "ATST96" to "OK",
    "ATI" to "ELM327 v1.4b",
    "STI" to "STN2120 v5.10.3",
    "0100" to "SEARCHING...\r4100BE3FA813",
    "ATDPN" to "A6",
)

val cheapClone = mapOf(
    "ATZ" to "\r\rELM327 v2.1",
    "ATE0" to "OK",
    "ATL0" to "?",
    "ATS0" to "ok",
    "ATH0" to "OK",
    "ATSP0" to "OK",
    "ATST96" to "?",
    "ATI" to "ELM327 v2.1",
    "STI" to "OK",
    "0100" to "searching...\r41  00 be 3f a8 13 ",
    "ATDPN" to "a6",
)
