package app.otto.sims

import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class SimCarServer(private val served: ServedCar, port: Int) : AutoCloseable {
    private val gauges = SimGauges(served.car.live)
    private val elm = SimElm(served.car, gauges)
    private val listener = ServerSocket(port, BACKLOG, InetAddress.getLoopbackAddress())
    private val traceClock = Executors.newSingleThreadScheduledExecutor { Thread(it, "sim-car-traces").apply { isDaemon = true } }
    private val scheduled = mutableListOf<ScheduledFuture<*>>()
    private var lastTrace: String? = served.traces.keys.firstOrNull()

    val port: Int get() = listener.localPort

    init {
        thread(isDaemon = true, name = "sim-car-listener") { acceptLinks() }
    }

    @Synchronized
    fun command(line: String): String {
        val word = line.trim().ifEmpty { lastTrace.orEmpty() }
        val steps = served.traces[word]
        return when {
            steps != null -> {
                lastTrace = word
                play(steps)
                "playing $word for ${steps.sumOf { it.seconds }} s"
            }
            word == IDLE -> {
                play(emptyList())
                "back to the car's live values"
            }
            word == RESET -> {
                play(emptyList())
                elm.restore(served.car)
                "codes and freeze frame restored, back to the car's live values"
            }
            else -> usage()
        }
    }

    @Synchronized
    fun usage(): String =
        "type a trace name and press Enter: ${served.traces.keys.joinToString()}. Enter alone plays ${lastTrace ?: "nothing"}. " +
            "$IDLE stops a trace. $RESET puts back the codes after a clear."

    override fun close() {
        listener.close()
        traceClock.shutdownNow()
    }

    private fun play(steps: List<SimStep>) {
        scheduled.forEach { it.cancel(false) }
        scheduled.clear()
        val starts = steps.runningFold(0) { at, step -> at + step.seconds }
        steps.forEachIndexed { index, step -> scheduled += traceClock.schedule({ gauges.show(step.live) }, starts[index].toLong(), TimeUnit.SECONDS) }
        scheduled += traceClock.schedule({ gauges.show(emptyMap()) }, starts.last().toLong(), TimeUnit.SECONDS)
    }

    private fun acceptLinks() {
        while (true) {
            val link = try {
                listener.accept()
            } catch (closed: SocketException) {
                if (listener.isClosed) return else throw closed
            }
            thread(isDaemon = true, name = "sim-car-link") { answer(link) }
        }
    }

    private fun answer(link: Socket) = link.use {
        println("adapter link opened from ${link.remoteSocketAddress}")
        val ended = try {
            relay(link)
            "closed"
        } catch (lost: SocketException) {
            "lost: ${lost.message}"
        }
        println("adapter link $ended")
    }

    private fun relay(link: Socket) {
        val input = link.getInputStream()
        val output = link.getOutputStream()
        val line = StringBuilder()
        while (true) {
            when (val read = input.read()) {
                END_OF_STREAM -> return
                CARRIAGE_RETURN -> {
                    output.write(elm.reply(line.toString()).encodeToByteArray())
                    output.flush()
                    line.clear()
                }
                LINE_FEED -> Unit
                else -> line.append(read.toChar())
            }
        }
    }

    private companion object {
        const val BACKLOG = 4
        const val END_OF_STREAM = -1
        const val CARRIAGE_RETURN = '\r'.code
        const val LINE_FEED = '\n'.code
        const val IDLE = "idle"
        const val RESET = "reset"
    }
}

private const val DEFAULT_PORT = 35000

fun main(args: Array<String>) {
    val file = File(requireNotNull(args.getOrNull(0)) { "name the served car's file" })
    val port = args.getOrNull(1)?.toInt() ?: DEFAULT_PORT
    val served = SimScenarios.served(file)
    SimCarServer(served, port).use { server ->
        println("ELM327 on 127.0.0.1:${server.port}, serving ${file.name}: VIN ${served.car.vin}, stored ${served.car.stored.joinToString().ifEmpty { "none" }}")
        println(server.usage())
        generateSequence(::readLine).forEach { println(server.command(it)) }
        println("no more typed commands; serving until stopped with Ctrl+C")
        CountDownLatch(1).await()
    }
}
