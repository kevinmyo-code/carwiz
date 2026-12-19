package app.otto.sims

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Vin
import app.otto.obd.AdapterStart
import app.otto.obd.ByteLink
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.obd.ReadyAdapter
import app.otto.obd.ScanOutcome
import app.otto.obd.openAdapter
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import java.io.File
import java.net.InetAddress
import java.net.Socket
import java.net.SocketException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class SimCarServerTest {
    private val served = SimScenarios.served(File(System.getProperty(PROMO_CARS), F150))
    private val lean = listOf("P0171", "P0174").map { requireNotNull(DtcCode.parse(it)) }

    @Test
    fun theAppsObdCodeScansTheServedCarOverASocket() = withAdapter { server, adapter ->
        val scan = (adapter.scan() as ScanOutcome.Scanned).scan
        assertEquals<Reading<Vin>>(Reading.Read(requireNotNull(Vin.parse(served.car.vin))), scan.vin)
        assertEquals(Reading.Read(lean), scan.stored)
        assertEquals(lean.first(), (adapter.freezeFrame() as Reading.Read).value.let { (it as FreezeFrame.Stored).code })
        assertEquals(Reading.Read(Unit), adapter.clearCodes())
        assertEquals(Reading.Read(emptyList()), adapter.codes(CodeKind.Stored))
        server.command("reset")
        assertEquals(Reading.Read(lean), adapter.codes(CodeKind.Stored))
    }

    @Test
    fun aTypedTraceNamePlaysItOnTheWallClock() = withAdapter { server, adapter ->
        assertTrue(adapter.rpm() < IDLE_TOP, "the car idles before the trace")
        server.command("rev")
        withTimeout(HOLD_WITHIN) { while (adapter.rpm() < HOLD_BOTTOM) delay(POLL) }
        server.command("idle")
        withTimeout(HOLD_WITHIN) { while (adapter.rpm() >= IDLE_TOP) delay(POLL) }
    }

    @Test
    fun theEchoAndLinefeedsFollowTheAtCommandsLikeARealElm327() = runBlocking {
        SimCarServer(served, 0).use { server ->
            Socket(InetAddress.getLoopbackAddress(), server.port).use { socket ->
                fun ask(command: String): String {
                    socket.getOutputStream().write("$command\r".encodeToByteArray())
                    val reply = StringBuilder()
                    while (!reply.endsWith(">")) reply.append(socket.getInputStream().read().toChar())
                    return reply.toString()
                }
                assertEquals("ATZ\rELM327 v1.5\r\r>", ask("ATZ"))
                assertEquals("ATE0\rOK\r\r>", ask("ATE0"))
                assertEquals("OK\r\n\r\n>", ask("ATL1"))
                assertEquals("43 02 01 71 01 74", ask("03").removeSuffix("\r\n\r\n>").chunked(2).joinToString(" "))
            }
        }
    }

    @Test
    fun theRevTraceGivesCodePlaybookTheFuelDeliveryVerdictOnBothBanks() {
        val playbook = listOf(ModelEvent.ToolCall("code_playbook", mapOf("code" to "P0171")), ModelEvent.Finished(ModelFinish.Stop))
        val said = listOf(ModelEvent.Text("Both banks stay lean at 2,500 rpm."), ModelEvent.Finished(ModelFinish.Stop))
        val scenario = SimScenario(
            "promo_f150",
            SimGarageCar("2017 Ford F-150", vinSaved = true, CarDetails("FORD", "F-150", 2017, Engine.Combustion(3.5, 6), Fuel.Gasoline), 54_000, null),
            SimAdapter.Connected,
            served.car,
            listOf(SimTurn("I held it at 2,500.", listOf(SimStep(IDLE_SECONDS, emptyMap())) + served.traces.getValue("rev"), TurnExpect(emptyList(), emptyList(), listOf("code_playbook"), false, emptyMap()))),
            emptyList(),
            null,
        )
        val record = runBlocking { SimWorld(scenario).call(ScriptedModel(listOf(playbook, said))) }
        val answer = record.turns.single().answers.single()
        assertTrue(record.passed, record.failures.joinToString())
        listOf(1, 2).forEach { bank -> assertTrue("Bank $bank: fuel delivery or a MAF sensor reading low likely" in answer, answer) }
    }

    private fun withAdapter(test: suspend (SimCarServer, ReadyAdapter) -> Unit) = runBlocking {
        SimCarServer(served, 0).use { server ->
            Socket(InetAddress.getLoopbackAddress(), server.port).use { socket ->
                SocketLink(socket).openAdapter { start ->
                    try {
                        test(server, (start as AdapterStart.Open).adapter)
                    } finally {
                        socket.close()
                    }
                }
            }
        }
    }

    private suspend fun ReadyAdapter.rpm(): Double = (live(LivePid.EngineSpeed) as Reading.Read).value

    private class SocketLink(private val socket: Socket) : ByteLink {
        override val incoming: Flow<ByteArray> = flow {
            val buffer = ByteArray(BUFFER)
            while (true) {
                val read = try {
                    socket.getInputStream().read(buffer)
                } catch (closed: SocketException) {
                    if (socket.isClosed) END_OF_STREAM else throw closed
                }
                if (read == END_OF_STREAM) break
                emit(buffer.copyOf(read))
            }
        }.flowOn(Dispatchers.IO)

        override suspend fun write(bytes: ByteArray) = withContext(Dispatchers.IO) { socket.getOutputStream().write(bytes) }
    }

    private companion object {
        const val PROMO_CARS = "otto.promo.cars"
        const val F150 = "f150_lean_fuel_delivery.json"
        const val IDLE_TOP = 1_000.0
        const val HOLD_BOTTOM = 2_200.0
        const val IDLE_SECONDS = 15
        const val BUFFER = 256
        const val END_OF_STREAM = -1
        val HOLD_WITHIN = 10.seconds
        val POLL = 0.2.seconds
    }
}
