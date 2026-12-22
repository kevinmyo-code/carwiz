package app.otto.graph

import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.model.Vin
import app.otto.obd.ByteLink
import app.otto.obd.LinkClosedException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow

internal class FakeCar(vin: Vin?, vararg says: Pair<String, String>) {
    private var replies = STANDARD + ("0902" to vinReply(vin)) + says

    fun says(vararg replies: Pair<String, String>) {
        this.replies += replies
    }

    fun answer(command: String): String = replies[command] ?: if (command.startsWith("AT")) "OK" else "NO DATA"

    private fun vinReply(vin: Vin?): String {
        val hex = vin?.value?.map { it.code.toString(16).uppercase().padStart(2, '0') } ?: return "NO DATA"
        return "014\r0:490201${hex.take(3).joinToString("")}\r1:${hex.subList(3, 10).joinToString("")}\r2:${hex.drop(10).joinToString("")}"
    }

    private companion object {
        val STANDARD = mapOf(
            "ATZ" to "ELM327 v1.5",
            "ATI" to "ELM327 v1.5",
            "STI" to "?",
            "ATDPN" to "A6",
            "0100" to "4100BE3FA813",
            "0120" to "412000000000",
            "03" to "4300",
            "07" to "4700",
            "0A" to "4A00",
            "0101" to "410100076500",
        )
    }
}

internal class OneDongle(private var car: FakeCar) : AdapterRadio {
    private var link: CarLink? = null

    override fun readiness(): RadioReadiness = RadioReadiness.Ready

    override fun sightings() = emptyFlow<NearbyAdapter>()

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> {
        delay(200.milliseconds)
        return Connection.Open(use(CarLink(car).also { link = it }))
    }

    fun moveTo(next: FakeCar) {
        car = next
        link?.unplug()
    }

    private class CarLink(private val car: FakeCar) : ByteLink {
        private val output = Channel<ByteArray>(Channel.UNLIMITED)

        override val incoming: Flow<ByteArray> = output.receiveAsFlow()

        override suspend fun write(bytes: ByteArray) {
            delay(30.milliseconds)
            val reply = "${car.answer(bytes.decodeToString().removeSuffix("\r"))}\r\r>"
            if (output.trySend(reply.encodeToByteArray()).isFailure) throw LinkClosedException()
        }

        fun unplug() {
            output.close()
        }
    }
}
