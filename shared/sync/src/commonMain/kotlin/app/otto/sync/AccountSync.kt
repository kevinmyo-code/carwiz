package app.otto.sync

import kotlin.concurrent.Volatile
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class AccountSync(
    stores: List<SyncedStore>,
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
    private val holds = MutableStateFlow(0)
    @Volatile private var signOutToMark = false
    private val schedule = SyncSchedule(appShown, stores.map { it.edits }.merge(), editWait, pullEvery, firstRetry, longestRetry, ::waiting)
    private val mutableState = MutableStateFlow(SyncState.Off)

    val state: StateFlow<SyncState> = mutableState.asStateFlow()

    suspend fun run() {
        signedIn.collectLatest { on -> if (on) keepInStep() else stayOff() }
    }

    suspend fun <T> held(work: suspend () -> T): T {
        holds.update { it + 1 }
        try {
            rounds.withLock { }
            return work()
        } finally {
            schedule.askNow()
            holds.update { it - 1 }
        }
    }

    suspend fun addToThisAccount() {
        val added = rounds.withLock { signedIn.value && guarded("the change of account") { round.addToThisAccount() } == true }
        if (!added) return
        mutableState.value = SyncState.Working
        schedule.askNow()
    }

    suspend fun deleteAccount(delete: suspend () -> Boolean): Boolean = held {
        val account = rounds.withLock { guarded("the ask for the account") { round.accountId() } }
        delete().also { deleted ->
            if (deleted) rounds.withLock { guarded("the end of the account") { round.forgetAccount(account) } }
        }
    }

    suspend fun sendWhatWaits() {
        val held = holds.filter { it > 0 }.map { }
        withTimeoutOrNull(LONGEST_LAST_ROUND) { merge(flow { emit(syncWhatWaits()) }, held).first() }
    }

    private suspend fun syncWhatWaits() = rounds.withLock {
        val nothingWaits = guarded("the look for what is waiting") { round.isAllOnTheAccount() } == true
        if (signedIn.value && holds.value == 0 && !nothingWaits) syncOnce()
    }

    private suspend fun stayOff() {
        mutableState.value = SyncState.Off
        signOutToMark = true
        rounds.withLock { signOutMarked() }
    }

    private suspend fun signOutMarked(): Boolean {
        if (!signOutToMark) return true
        round.forgetKey()
        signOutToMark = guarded("the mark of a sign-out") { round.markSignedOut() } != true
        return !signOutToMark
    }

    private suspend fun keepInStep() = coroutineScope {
        mutableState.value = SyncState.Working
        schedule.startOver()
        launch { schedule.watch() }
        combine(callUp, holds) { calling, holding -> calling || holding > 0 }.distinctUntilChanged().collectLatest { paused ->
            while (!paused) {
                holds.first { it == 0 }
                schedule.roundStarts()
                val end = rounds.withLock { if (holds.value == 0) syncOnce() else null } ?: continue
                if (end == RoundEnd.SignedOut) tellSignedOut()
                schedule.untilDue(stateAfter(end))
            }
        }
    }

    private suspend fun syncOnce(): RoundEnd {
        val end = if (signOutMarked()) guarded("a round") { round.run() } ?: AN_EXCEPTION else SIGN_OUT_NOT_MARKED
        mutableState.value = stateAfter(end)
        return end
    }

    private suspend fun waiting(): Map<String, String?>? = guarded("the look for what is waiting") { rounds.withLock { round.waiting() } }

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

    private fun stateAfter(end: RoundEnd): SyncState = when (end) {
        RoundEnd.InStep -> SyncState.InStep
        RoundEnd.AnotherAccount -> SyncState.AnotherAccount
        RoundEnd.Full -> SyncState.Full
        RoundEnd.NotSetUp -> SyncState.NotSetUp
        RoundEnd.SignedOut, RoundEnd.WrongKey, is RoundEnd.StartOver, is RoundEnd.Failed -> SyncState.Waiting
    }

    companion object {
        val EDIT_WAIT = 10.seconds
        val PULL_EVERY = 5.minutes
        val FIRST_RETRY = 15.seconds
        val LONGEST_RETRY = 30.minutes
        val LONGEST_LAST_ROUND = 10.seconds
        private val AN_EXCEPTION = RoundEnd.Failed("an exception")
        private val SIGN_OUT_NOT_MARKED = RoundEnd.Failed("the sign-out could not be marked")
    }
}
