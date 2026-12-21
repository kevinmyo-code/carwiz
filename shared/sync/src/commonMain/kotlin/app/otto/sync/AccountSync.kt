package app.otto.sync

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class AccountSync(
    private val stores: List<SyncedStore>,
    server: SyncServer,
    cipher: SyncCipher,
    build: String,
    private val signedIn: StateFlow<Boolean>,
    appShown: Flow<Boolean>,
    private val callUp: Flow<Boolean>,
    private val signedOut: suspend () -> Unit,
    private val log: (String) -> Unit,
    editWait: Duration = EDIT_WAIT,
    pullEvery: Duration = PULL_EVERY,
    firstRetry: Duration = FIRST_RETRY,
    longestRetry: Duration = LONGEST_RETRY,
) {
    private val round = AccountRound(stores, server, cipher, build, log)
    private val rounds = Mutex()
    private val schedule = SyncSchedule(appShown, stores.map { it.edits }.merge(), editWait, pullEvery, firstRetry, longestRetry, ::waiting)
    private val mutableState = MutableStateFlow(SyncState.Off)

    val state: StateFlow<SyncState> = mutableState.asStateFlow()

    suspend fun run() {
        signedIn.collectLatest { on -> if (on) keepInStep() else stayOff() }
    }

    suspend fun <T> held(work: suspend () -> T): T = rounds.withLock { work() }

    suspend fun addToThisAccount() {
        held {
            dropMarks { it.account != round.account }
            if (signedIn.value) mutableState.value = SyncState.Working
        }
        schedule.askNow()
    }

    suspend fun forgetAccount() = held {
        dropMarks { true }
        round.forgetKey()
    }

    private suspend fun stayOff() = held {
        round.forgetKey()
        mutableState.value = SyncState.Off
    }

    private suspend fun keepInStep() = coroutineScope {
        mutableState.value = SyncState.Working
        schedule.startOver()
        launch { schedule.watch() }
        callUp.distinctUntilChanged().collectLatest { up ->
            while (!up) {
                schedule.roundStarts()
                val end = held { syncOnce().also { mutableState.value = stateAfter(it) } }
                if (end == RoundEnd.SignedOut) tellSignedOut()
                schedule.untilDue(stateAfter(end))
            }
        }
    }

    private suspend fun syncOnce(): RoundEnd = guarded("a round") { round.run() } ?: RoundEnd.Failed("an exception")

    private suspend fun waiting(): Map<String, String?>? = guarded("the look for what is waiting") { held { round.waiting() } }

    private suspend fun tellSignedOut() = withContext(NonCancellable) { guarded("the sign-out") { signedOut() } }

    private suspend fun <T> guarded(what: String, work: suspend () -> T): T? = try {
        work()
    } catch (stopped: CancellationException) {
        currentCoroutineContext().ensureActive()
        failed(what, stopped)
    } catch (unexpected: Exception) {
        failed(what, unexpected)
    }

    private fun failed(what: String, cause: Exception): Nothing? {
        log("account sync $what failed: ${cause::class.simpleName}")
        return null
    }

    private suspend fun dropMarks(untrusted: (SyncMarks) -> Boolean) {
        for (store in stores) {
            var hadMarks = false
            val saved = store.update(Arriving.Nothing) { now ->
                hadMarks = now.marks?.let(untrusted) == true
                if (hadMarks) PartsChange(emptyMap(), emptySet()) { null } else null
            }
            if (hadMarks && !saved) log("account sync store=${store.name.wire} outcome=marks_not_dropped")
        }
    }

    private fun stateAfter(end: RoundEnd): SyncState = when (end) {
        RoundEnd.InStep -> SyncState.InStep
        RoundEnd.AnotherAccount -> SyncState.AnotherAccount
        RoundEnd.Full -> SyncState.Full
        RoundEnd.NotSetUp -> SyncState.NotSetUp
        RoundEnd.SignedOut, is RoundEnd.StartOver, is RoundEnd.Failed -> SyncState.Waiting
    }

    companion object {
        val EDIT_WAIT = 10.seconds
        val PULL_EVERY = 5.minutes
        val FIRST_RETRY = 15.seconds
        val LONGEST_RETRY = 30.minutes
    }
}
