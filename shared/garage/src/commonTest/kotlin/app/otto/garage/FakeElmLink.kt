package app.otto.garage

import app.otto.obd.ByteLink
import app.otto.obd.LinkClosedException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

val healthyCar = mapOf(
    "ATZ" to "ELM327 v1.5",
    "ATE0" to "OK",
    "ATL0" to "OK",
    "ATS0" to "OK",
    "ATH0" to "OK",
    "ATSP0" to "OK",
    "ATST96" to "OK",
    "ATI" to "ELM327 v1.5",
    "STI" to "?",
    "0100" to "4100BE3FA813",
    "ATDPN" to "A6",
    "0902" to "NO DATA",
    "03" to "4300",
    "07" to "4700",
    "0A" to "4A00",
    "0101" to "410100076500",
)

class FakeElmLink(var replies: Map<String, String> = healthyCar, var dropsOn: String? = null) : ByteLink {
    private val output = Channel<ByteArray>(Channel.UNLIMITED)
    val sent = mutableListOf<String>()
    var silentOn: Set<String> = emptySet()

    override val incoming: Flow<ByteArray> = output.receiveAsFlow()

    override suspend fun write(bytes: ByteArray) {
        val command = bytes.decodeToString().removeSuffix("\r")
        sent += command
        if (command == dropsOn) drop()
        if (command in silentOn) return
        val reply = "${replies[command] ?: "?"}\r\r>".encodeToByteArray()
        if (output.trySend(reply).isFailure) throw LinkClosedException()
    }

    fun drop() {
        output.close()
    }
}
