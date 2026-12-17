package app.otto.sims

import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.obd.ByteLink
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow

class SimRadio(@Volatile private var car: SimCar, private val gauges: SimGauges, private val pluggedIn: Boolean) : AdapterRadio {
    override fun readiness() = RadioReadiness.Ready

    override fun sightings(): Flow<NearbyAdapter> = flow {
        if (pluggedIn) emit(ADAPTER)
        awaitCancellation()
    }

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> = Connection.Open(use(EmulatedElm()))

    private inner class EmulatedElm : ByteLink {
        private val output = Channel<ByteArray>(Channel.UNLIMITED)

        override val incoming: Flow<ByteArray> = output.receiveAsFlow()

        override suspend fun write(bytes: ByteArray) {
            val command = bytes.decodeToString().trim().uppercase()
            val answer = car.answer(command, gauges)
            car = car.after(command)
            output.send("$answer\r\r>".encodeToByteArray())
        }
    }

    companion object {
        val ADAPTER = NearbyAdapter("00:04:3E:51:0C:7A", "OBDLink CX")
    }
}
