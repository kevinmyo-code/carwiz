package app.otto.garage

import app.otto.obd.AdapterProfile
import app.otto.obd.AdapterStart
import app.otto.obd.DebugLog
import app.otto.obd.FrameWanted
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
import app.otto.obd.ScanAsks
import app.otto.obd.ScanOutcome
import app.otto.obd.openAdapter
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class AdapterLink(
    private val radio: AdapterRadio,
    private val time: TimeSource,
    private val log: DebugLog = DebugLog.Off,
    private val allowed: Flow<Boolean> = flowOf(true),
    private val inUse: StateFlow<Boolean> = MutableStateFlow(false),
    private val outlivesBluetoothOff: Boolean = false,
) {
    private val current = MutableStateFlow<LinkState>(LinkState.Idle)
    private val open = MutableStateFlow<ReadyAdapter?>(null)
    private val wanted = MutableStateFlow<Hold?>(null)
    private val sleeping = MutableStateFlow<Hold?>(null)
    private val linkChange = Mutex()
    private var restorable = true

    val state: StateFlow<LinkState> = current.asStateFlow()

    val ready: StateFlow<ReadyAdapter?> = open.asStateFlow()

    val held: Flow<NearbyAdapter?> = combine(current, wanted) { state, hold ->
        when (state) {
            LinkState.Idle -> hold?.adapter
            is LinkState.Lost -> hold?.takeIf { it.keptSaved }?.adapter
            else -> state.heldAdapter
        }
    }.distinctUntilChanged()

    val stateWithoutFalseIdle: Flow<LinkState> = combine(current, wanted) { state, hold -> state.takeUnless { it == LinkState.Idle && hold != null } }
        .filterNotNull()
        .distinctUntilChanged()

    suspend fun run() = coroutineScope {
        launch { inUse.filter { it }.collect { comeIntoUse() } }
        combine(wanted, allowed.distinctUntilChanged(), sleeping) { hold, open, asleep ->
            Triple(hold, open, hold != null && hold === asleep)
        }.distinctUntilChanged().onEach { (hold, open, asleep) ->
            hold?.pausing = !open && !asleep
        }.collectLatest { (hold, open, asleep) ->
            when {
                hold == null -> current.value = LinkState.Idle
                hold.ended -> Unit
                asleep -> current.value = LinkState.Asleep(hold.adapter)
                open -> keepOpen(hold)
                else -> pause(hold)
            }
        }
    }

    fun restore(adapter: NearbyAdapter, known: AdapterProfile?) {
        if (!restorable) return
        log(adapter, "held again after a restart")
        replace(Hold(adapter, known, restored = true))
    }

    private fun comeIntoUse() {
        val held = wanted.value ?: return
        if (current.value is LinkState.Reconnecting) log(held.adapter, "trying now: the app opened or a call started")
        tryNow(held)
    }

    fun nearby(address: String) {
        val held = wanted.value?.takeIf { it.adapter.address.equals(address, ignoreCase = true) } ?: return
        log(held.adapter, "seen nearby by the phone")
        tryNow(held)
    }

    private fun tryNow(held: Hold) {
        held.tryNow()
        wake()
    }

    fun wake() {
        val asleep = sleeping.getAndUpdate { null } ?: return
        log(asleep.adapter, "woken")
    }

    fun use(adapter: NearbyAdapter, known: AdapterProfile?) {
        val held = wanted.value
        if (held != null && !held.ended && held.adapter.address == adapter.address) return wake()
        log(adapter, "used")
        replace(Hold(adapter, known, restored = false))
    }

    fun release() {
        val held = wanted.value ?: return
        log(held.adapter, "released")
        replace(null)
    }

    suspend fun scan(adapter: NearbyAdapter, known: AdapterProfile?, asks: ScanAsks = ScanAsks()): Connection<ScanOutcome> {
        val asked = ScanAsk(asks)
        if (askHeld(adapter, asked)) wake() else replace(Hold(adapter, known, restored = false).also { it.ask(asked) })
        return asked.reply.await()
    }

    suspend fun scanOpenLink(adapter: NearbyAdapter, frameWanted: FrameWanted = FrameWanted.Always): Connection<ScanOutcome> {
        val scan = ScanAsk(ScanAsks(frameWanted))
        val asked = linkChange.withLock {
            val open = (current.value as? LinkState.Connected)?.adapter?.address == adapter.address
            open && askHeld(adapter, scan)
        }
        return if (asked) scan.reply.await() else Connection.Failed(ScanProblem.LinkLost)
    }

    private fun askHeld(adapter: NearbyAdapter, asked: ScanAsk): Boolean {
        val held = wanted.value ?: return false
        return held.adapter.address == adapter.address && held.ask(asked)
    }

    private fun replace(next: Hold?) {
        restorable = false
        val previous = wanted.value
        wanted.value = next
        sleeping.value = null
        previous?.end()
    }

    private suspend fun pause(hold: Hold) {
        log(hold.adapter, "paused until the app or the service is in the foreground")
        settle(hold, ScanProblem.Paused, LinkState.Paused(hold.adapter))
    }

    private suspend fun keepOpen(hold: Hold) {
        val adapter = hold.adapter
        var profile = hold.known
        var attempt = 0
        var failingSince: TimeMark? = null
        current.value = LinkState.Connecting(adapter)
        while (true) {
            val problem = connectOnce(hold, profile) { ready ->
                profile = ready.profile
                hold.hasWorked = true
                attempt = 0
                failingSince = null
            }
            if (problem == ScanProblem.BluetoothOff && outlivesBluetoothOff && hold.hasWorked && !inUse.value) return sleep(hold, problem, "Bluetooth went off")
            val after = afterFailure(problem, hold)
            if (after != AfterFailure.Retry) {
                log(adapter, "lost: $problem")
                hold.keptSaved = after == AfterFailure.StopAndKeepSaved
                settle(hold, problem, LinkState.Lost(adapter, problem))
                hold.end()
                return
            }
            val failing = (failingSince ?: time.markNow().also { failingSince = it }).elapsedNow()
            if (failing >= SLEEP_AFTER_FAILING_FOR && !inUse.value) return sleep(hold, problem, "$failing of failed tries")
            attempt++
            val wait = reconnectDelay(attempt)
            log(adapter, "attempt $attempt in $wait after $problem")
            settle(hold, problem, LinkState.Reconnecting(adapter, attempt))
            hold.awaitTryOr(wait)
        }
    }

    private fun afterFailure(problem: ScanProblem, hold: Hold): AfterFailure = when {
        !hold.hasWorked -> AfterFailure.StopAndForget
        problem == ScanProblem.BluetoothOff && outlivesBluetoothOff -> AfterFailure.Retry
        else -> stopping[problem] ?: AfterFailure.Retry
    }

    private suspend fun sleep(hold: Hold, problem: ScanProblem, why: String) {
        log(hold.adapter, "asleep after $why, until the app opens, a call starts, a scan, or the phone sees it nearby")
        settle(hold, problem, LinkState.Asleep(hold.adapter))
        sleeping.value = hold
    }

    private suspend fun settle(hold: Hold, problem: ScanProblem, next: LinkState) = linkChange.withLock {
        current.value = next
        hold.failWaiting(problem)
    }

    private suspend fun connectOnce(hold: Hold, known: AdapterProfile?, opened: (ReadyAdapter) -> Unit): ScanProblem {
        val connection = radio.connect(hold.adapter) { link ->
            link.openAdapter(known, log) { start ->
                when (start) {
                    AdapterStart.AdapterSilent -> ScanProblem.AdapterSilent
                    AdapterStart.LinkLost -> ScanProblem.LinkLost
                    is AdapterStart.Open -> {
                        opened(start.adapter)
                        log(hold.adapter, "connected")
                        current.value = LinkState.Connected(hold.adapter)
                        open.value = start.adapter
                        try {
                            hold.serve(start.adapter)
                        } finally {
                            open.value = null
                        }
                        log(hold.adapter, "dropped")
                        ScanProblem.LinkLost
                    }
                }
            }
        }
        return when (connection) {
            is Connection.Failed -> connection.problem
            is Connection.Open -> connection.value
        }
    }

    private fun log(adapter: NearbyAdapter, message: String) = log.write(LogTopic.Ble, "link ${adapter.address} $message")

    private class ScanAsk(val asks: ScanAsks) {
        val reply = CompletableDeferred<Connection<ScanOutcome>>()
    }

    private class Hold(val adapter: NearbyAdapter, val known: AdapterProfile?, restored: Boolean) {
        private val requests = Channel<ScanAsk>(Channel.UNLIMITED) {
            it.reply.complete(Connection.Failed(ScanProblem.LinkLost))
        }
        private val tryAsked = Channel<Unit>(Channel.CONFLATED)

        val ended: Boolean get() = requests.isClosedForSend

        @Volatile var keptSaved = false

        @Volatile var hasWorked = restored

        @Volatile var pausing = false

        fun ask(asked: ScanAsk): Boolean {
            val taken = requests.trySend(asked).isSuccess
            if (taken) tryNow()
            return taken
        }

        suspend fun serve(ready: ReadyAdapter) = coroutineScope {
            val answering = launch {
                for (asked in requests) {
                    tryAsked.tryReceive()
                    try {
                        asked.reply.complete(Connection.Open(ready.scan(asked.asks)))
                    } finally {
                        asked.reply.complete(if (pausing) Connection.Failed(ScanProblem.Paused) else Connection.Open(ScanOutcome.LinkLost))
                    }
                }
            }
            ready.awaitClosed()
            answering.cancel()
        }

        fun tryNow() {
            tryAsked.trySend(Unit)
        }

        suspend fun awaitTryOr(wait: Duration) {
            withTimeoutOrNull(wait) { tryAsked.receive() }
        }

        fun failWaiting(problem: ScanProblem) {
            while (true) requests.tryReceive().getOrNull()?.reply?.complete(Connection.Failed(problem)) ?: break
            tryAsked.tryReceive()
        }

        fun end() {
            requests.close()
            failWaiting(ScanProblem.LinkLost)
        }
    }

    private enum class AfterFailure { Retry, StopAndForget, StopAndKeepSaved }

    private companion object {
        val stopping = mapOf(
            ScanProblem.NotAllowed to AfterFailure.StopAndKeepSaved,
            ScanProblem.BluetoothOff to AfterFailure.StopAndForget,
            ScanProblem.LocationOff to AfterFailure.StopAndForget,
            ScanProblem.NotAnAdapter to AfterFailure.StopAndForget,
        )
    }
}
