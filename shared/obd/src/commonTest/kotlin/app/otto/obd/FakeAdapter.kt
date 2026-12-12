package app.otto.obd

import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class FakeAdapter(
    private val scope: CoroutineScope,
    var replies: Map<String, String>,
    private val delays: Map<String, Duration> = emptyMap(),
    private val echo: Boolean = false,
    private val afterProtocolClose: Map<String, String> = emptyMap(),
    private val dropsOn: String? = null,
    private val onProtocol: Map<String, Map<String, String>> = emptyMap(),
) : ByteLink {
    private val output = Channel<ByteArray>(Channel.UNLIMITED)
    private var protocolClosed = false
    private var protocol: String? = null
    val sent = mutableListOf<String>()

    override val incoming: Flow<ByteArray> = output.receiveAsFlow()

    fun drop() {
        output.close()
    }

    override suspend fun write(bytes: ByteArray) {
        val command = bytes.decodeToString().removeSuffix("\r")
        sent += command
        if (command == dropsOn) return drop()
        if (command == "ATPC") protocolClosed = true
        if (command.startsWith("ATTP") || command.startsWith("ATSP")) protocol = command
        val answer = onProtocol[protocol]?.get(command)
            ?: afterProtocolClose[command]?.takeIf { protocolClosed }
            ?: replies[command]
            ?: "?"
        val reply = (if (echo) "$command\r" else "") + answer + "\r\r>"
        scope.launch {
            delay(delays[command] ?: Duration.ZERO)
            reply.encodeToByteArray().toList().chunked(BLE_CHUNK).forEach { output.send(it.toByteArray()) }
        }
    }

    private companion object {
        const val BLE_CHUNK = 20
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
