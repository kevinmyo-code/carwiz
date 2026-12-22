package app.otto.garage

import app.otto.obd.ByteLink
import app.otto.obd.LinkClosedException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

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
    "0120" to "412000000000",
    "ATDPN" to "A6",
    "0902" to "NO DATA",
    "03" to "4300",
    "07" to "4700",
    "0A" to "4A00",
    "0101" to "410100076500",
)

class FakeElmLink(
    var replies: Map<String, String> = healthyCar,
    var dropsOn: String? = null,
    private val slowReplies: SlowReplies? = null,
    var afterSent: Map<String, Map<String, String>> = emptyMap(),
) : ByteLink {
    private val output = Channel<ByteArray>(Channel.UNLIMITED)
    val sent = mutableListOf<String>()
    var silent = false
    var refusesWrites = false

    override val incoming: Flow<ByteArray> = output.receiveAsFlow()

    override suspend fun write(bytes: ByteArray) {
        if (refusesWrites) throw LinkClosedException()
        val command = bytes.decodeToString().removeSuffix("\r")
        sent += command
        if (silent) return
        if (command == dropsOn) drop()
        val reply = "${replies[command] ?: "?"}\r\r>".encodeToByteArray()
        afterSent[command]?.let { replies = replies + it }
        val takes = slowReplies?.takes?.get(command)
        if (takes != null) {
            slowReplies.scope.launch {
                delay(takes)
                output.trySend(reply)
            }
            return
        }
        if (output.trySend(reply).isFailure) throw LinkClosedException()
    }

    fun drop() {
        output.close()
    }
}

class SlowReplies(val scope: CoroutineScope, val takes: Map<String, Duration>)
