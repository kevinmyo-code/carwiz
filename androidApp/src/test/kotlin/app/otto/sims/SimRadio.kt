package app.otto.sims

import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.garage.ScanProblem
import app.otto.obd.ByteLink
import app.otto.obd.LinkClosedException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.onClosed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow

class SimRadio(car: SimCar, gauges: SimGauges, guest: SimCar?, plugged: SimPlug) : AdapterRadio {
    private val elms = buildMap {
        put(SimPlug.InUsersCar, SimElm(car, gauges))
        guest?.let { put(SimPlug.InGuestCar, SimElm(it, SimGauges(it.live))) }
    }
    private val plug = MutableStateFlow(plugged)
    private var open: EmulatedElm? = null

    val plugged: SimPlug get() = plug.value

    @Synchronized
    fun plug(into: SimPlug) {
        require(into == SimPlug.Unplugged || into in elms) { "the adapter cannot go $into: the scenario has no such car" }
        if (into == plug.value) return
        plug.value = into
        open?.close()
        open = null
    }

    override fun readiness() = RadioReadiness.Ready

    override fun sightings(): Flow<NearbyAdapter> = flow {
        plug.first { it != SimPlug.Unplugged }
        emit(ADAPTER)
        awaitCancellation()
    }

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> {
        val link = opened() ?: return Connection.Failed(ScanProblem.CouldNotConnect)
        return Connection.Open(use(link))
    }

    @Synchronized
    private fun opened(): EmulatedElm? = elms[plug.value]?.let(::EmulatedElm)?.also { open = it }

    private class EmulatedElm(private val elm: SimElm) : ByteLink {
        private val output = Channel<ByteArray>(Channel.UNLIMITED)

        override val incoming: Flow<ByteArray> = output.receiveAsFlow()

        override suspend fun write(bytes: ByteArray) {
            if (output.isClosedForSend) throw LinkClosedException()
            output.trySend(elm.reply(bytes.decodeToString()).encodeToByteArray()).onClosed { throw LinkClosedException() }
        }

        fun close() {
            output.close()
        }
    }

    companion object {
        val ADAPTER = NearbyAdapter("00:04:3E:51:0C:7A", "OBDLink CX")
    }
}
